package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class FallDetectionAlarmingEventService(
    private val eventProcessors: List<EventProcessor<FallDetectionEventData>>,
    private val alarmEndedProcessors: List<EventProcessor<AlarmingEventData.Ended>>
) : AlarmingEventService {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FallDetection)
    private val lastEventSentTimes = ConcurrentHashMap<String, OffsetDateTime>()
    private val currentlyProcessedEventsPerStream = ConcurrentHashMap<String, FallDetectionEventTimeFrame>()

    fun coordinateEvents(
        telemetry: FallDetectionTelemetry,
        smoothingResult: FallDetectionSmoothingResult,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) {
        if (!smoothingResult.isFallDetected) {
            handleNoDetection(telemetry)
            return
        }
        val eventTimeFrame = currentlyProcessedEventsPerStream.getOrPut(telemetry.streamId) {
            createEventTimeFrame(telemetry = telemetry, eventingSettings = eventingSettings)
        }
        tickTelemetry(telemetry = telemetry, smoothingResult = smoothingResult, eventTimeFrame = eventTimeFrame)
    }

    override fun disableAlarmingForStream(streamId: String) {
        currentlyProcessedEventsPerStream.remove(streamId)
        lastEventSentTimes.remove(streamId)
    }

    private fun tickTelemetry(
        telemetry: FallDetectionTelemetry,
        smoothingResult: FallDetectionSmoothingResult,
        eventTimeFrame: FallDetectionEventTimeFrame
    ) {
        if (
            eventTimeFrame.hasDeadTimeElapsed(telemetry.timestamp) &&
            eventTimeFrame.hasCooldownElapsed(telemetry.timestamp)
        ) {
            val eventDataToProcess = FallDetectionEventData(
                alarmId = eventTimeFrame.alarmId,
                state = when (eventTimeFrame.dispatched) {
                    true -> ActiveAlarmingEventState.CONTINUED
                    false -> ActiveAlarmingEventState.NEW
                },
                streamId = telemetry.streamId,
                telemetry = telemetry,
                smoothingResult = smoothingResult
            )
            processEvent(eventData = eventDataToProcess, telemetryTimestamp = telemetry.timestamp)
            eventTimeFrame.dispatched = true
        }
    }

    private fun handleNoDetection(telemetry: FallDetectionTelemetry) {
        val removedTimeFrame = currentlyProcessedEventsPerStream.remove(telemetry.streamId)
        if (removedTimeFrame?.dispatched != true) return
        val eventData = AlarmingEventData.Ended(
            alarmId = removedTimeFrame.alarmId,
            streamId = removedTimeFrame.streamId,
            endTimestamp = telemetry.timestamp
        )
        logger.info { "Notifying about Fall Detection alarm ended for alarmID: ${removedTimeFrame.alarmId}" }
        alarmEndedProcessors.forEach { it.processEvent(eventData) }
    }

    private fun processEvent(eventData: FallDetectionEventData, telemetryTimestamp: OffsetDateTime) {
        logger.info {
            "Processing fall detection event for stream [ ${eventData.streamId} ], " +
                "event's telemetry timestamp: ${eventData.telemetry.timestamp},"
        }
        eventProcessors.forEach { it.processEvent(eventData) }
        lastEventSentTimes[eventData.streamId] = telemetryTimestamp
    }

    private fun createEventTimeFrame(
        telemetry: FallDetectionTelemetry,
        eventingSettings: AnalyticsEventingSettingsDTO
    ): FallDetectionEventTimeFrame = FallDetectionEventTimeFrame(
        streamId = telemetry.streamId,
        deadTimeEnd = telemetry.timestamp.plusSeconds(eventingSettings.delayTimeSeconds.toLong()),
        nextEventCooldownSeconds = eventingSettings.alarmingSettings.nextEventCooldownSeconds
    )

    private class FallDetectionEventTimeFrame(
        val streamId: String,
        val deadTimeEnd: OffsetDateTime,
        val nextEventCooldownSeconds: Int
    ) {
        val alarmId = UUID.randomUUID().toString()
        var dispatched = false
    }

    private fun FallDetectionEventTimeFrame.hasCooldownElapsed(telemetryTimestamp: OffsetDateTime): Boolean {
        val lastEventSendTime = lastEventSentTimes[streamId]
        return lastEventSendTime == null || telemetryTimestamp >= lastEventSendTime.plusSeconds(nextEventCooldownSeconds.toLong())
    }

    private fun FallDetectionEventTimeFrame.hasDeadTimeElapsed(telemetryTimestamp: OffsetDateTime) =
        telemetryTimestamp >= deadTimeEnd
}
