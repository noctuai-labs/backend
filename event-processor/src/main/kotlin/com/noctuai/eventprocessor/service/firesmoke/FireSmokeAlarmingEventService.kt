package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumMapOf
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.EnumMap
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

@Service
class FireSmokeAlarmingEventService(
    private val eventProcessors: List<EventProcessor<FireSmokeEventData>>,
    private val alarmEndedProcessors: List<EventProcessor<AlarmingEventData.Ended>>
) : AlarmingEventService {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> =
        enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)
    private val lastEventSentTimesPerType = ConcurrentHashMap<String, EnumMap<FireSmokeEventType, OffsetDateTime>>()
    private val currentlyProcessedEventsForStream =
        ConcurrentHashMap<String, EnumMap<FireSmokeEventType, FireSmokeEventTimeFrame>>()

    fun coordinateEvents(telemetry: FireSmokeTelemetry, eventingSettings: AnalyticsEventingSettingsDTO) {
        processTelemetryForAnalyticsEvent(
            eventingSettings = eventingSettings,
            status = telemetry.fire.status,
            telemetry = telemetry,
            eventType = telemetry.analyticsType.getFireEventType()
        )
        processTelemetryForAnalyticsEvent(
            eventingSettings = eventingSettings,
            status = telemetry.smoke.status,
            telemetry = telemetry,
            eventType = telemetry.analyticsType.getSmokeEventType()
        )
    }

    override fun disableAlarmingForStream(streamId: String) {
        currentlyProcessedEventsForStream.remove(streamId)
        lastEventSentTimesPerType.remove(streamId)
    }

    private fun processTelemetryForAnalyticsEvent(
        eventingSettings: AnalyticsEventingSettingsDTO,
        status: TelemetryFireSmokeStatus,
        telemetry: FireSmokeTelemetry,
        eventType: FireSmokeEventType
    ) {
        when (status) {
            TelemetryFireSmokeStatus.NOT_DETECTED -> handleNoDetection(telemetry = telemetry, eventType = eventType)
            TelemetryFireSmokeStatus.DETECTED -> processTelemetryForDetectedAnalyticsEvent(
                telemetry = telemetry,
                eventType = eventType,
                eventingSettings = eventingSettings
            )
        }
    }

    private fun handleNoDetection(
        telemetry: FireSmokeTelemetry,
        eventType: FireSmokeEventType
    ) {
        val removedTimeFrame = currentlyProcessedEventsForStream[telemetry.streamId]?.remove(eventType)
        if (removedTimeFrame?.dispatched != true) return
        val eventData = AlarmingEventData.Ended(
            alarmId = removedTimeFrame.alarmId,
            streamId = removedTimeFrame.streamId,
            endTimestamp = telemetry.timestamp
        )
        logger.info { "Notifying about $eventType alarm ended for alarmID: ${removedTimeFrame.alarmId}" }
        alarmEndedProcessors.forEach { it.processEvent(eventData) }
    }

    private fun processTelemetryForDetectedAnalyticsEvent(
        telemetry: FireSmokeTelemetry,
        eventType: FireSmokeEventType,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) {
        val eventTimeFrame =
            currentlyProcessedEventsForStream
                .getOrPut(telemetry.streamId) { enumMapOf() }
                .getOrPut(eventType) { createFireSmokeEventTimeFrame(telemetry, eventingSettings) }

        tickTelemetry(telemetry, eventTimeFrame, eventType)
    }

    private fun tickTelemetry(
        telemetry: FireSmokeTelemetry,
        eventTimeFrame: FireSmokeEventTimeFrame,
        eventType: FireSmokeEventType
    ) {
        if (
            eventTimeFrame.hasDeadTimeElapsed(telemetry.timestamp) &&
            eventTimeFrame.hasCooldownElapsed(telemetry.timestamp, eventType)
        ) {
            val eventDataToProcess = FireSmokeEventData(
                alarmId = eventTimeFrame.alarmId,
                state = when (eventTimeFrame.dispatched) {
                    true -> ActiveAlarmingEventState.CONTINUED
                    false -> ActiveAlarmingEventState.NEW
                },
                streamId = telemetry.streamId,
                telemetry = telemetry,
                eventType = eventType
            )
            processEvent(eventData = eventDataToProcess, telemetryTimestamp = telemetry.timestamp)
            eventTimeFrame.dispatched = true
        }
    }

    private fun processEvent(eventData: FireSmokeEventData, telemetryTimestamp: OffsetDateTime) {
        logger.info {
            "Processing ${eventData.eventType} detection event for stream [ ${eventData.streamId} ], " +
                "event's telemetry timestamp: ${eventData.telemetry.timestamp},"
        }
        eventProcessors.forEach { it.processEvent(eventData) }
        lastEventSentTimesPerType.getOrPut(eventData.streamId) {
            enumMapOf()
        }[eventData.eventType] = telemetryTimestamp
    }

    private fun createFireSmokeEventTimeFrame(
        telemetry: FireSmokeTelemetry,
        cachedAnalyticsSettings: AnalyticsEventingSettingsDTO
    ): FireSmokeEventTimeFrame = FireSmokeEventTimeFrame(
        streamId = telemetry.streamId,
        deadTimeEnd = telemetry.timestamp + cachedAnalyticsSettings.delayTimeSeconds.seconds,
        nextEventCooldownSeconds = cachedAnalyticsSettings.alarmingSettings.nextEventCooldownSeconds
    )

    private class FireSmokeEventTimeFrame(
        val streamId: String,
        val deadTimeEnd: OffsetDateTime,
        val nextEventCooldownSeconds: Int
    ) {
        val alarmId = UUID.randomUUID().toString()
        var dispatched = false
    }

    private fun FireSmokeEventTimeFrame.hasCooldownElapsed(
        telemetryTimestamp: OffsetDateTime,
        eventType: FireSmokeEventType
    ): Boolean {
        val lastEventSentTime = lastEventSentTimesPerType[streamId]?.get(eventType)
        return lastEventSentTime == null || telemetryTimestamp >= lastEventSentTime + nextEventCooldownSeconds.seconds
    }

    private fun FireSmokeEventTimeFrame.hasDeadTimeElapsed(telemetryTimestamp: OffsetDateTime) =
        telemetryTimestamp >= deadTimeEnd

    private fun FireSmokeAnalyticsType.getFireEventType() = when (this) {
        FireSmokeAnalyticsType.FIRE_SMOKE -> FireSmokeEventType.FIRE
        FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL -> FireSmokeEventType.FIRE_TUNNEL
    }

    private fun FireSmokeAnalyticsType.getSmokeEventType() = when (this) {
        FireSmokeAnalyticsType.FIRE_SMOKE -> FireSmokeEventType.SMOKE
        FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL -> FireSmokeEventType.SMOKE_TUNNEL
    }
}
