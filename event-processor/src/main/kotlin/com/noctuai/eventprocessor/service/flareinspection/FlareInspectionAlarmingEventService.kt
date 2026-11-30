package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.extensions.toBoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

@Service
class FlareInspectionAlarmingEventService(
    private val eventProcessors: List<EventProcessor<FlareInspectionEventData>>,
    private val alarmEndedProcessors: List<EventProcessor<AlarmingEventData.Ended>>
) : AlarmingEventService {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FlareInspection)

    private val currentlyProcessedEventFrames = ConcurrentHashMap<String, Map<FlareZoneEventKey, FlareEventTimeFrame>>()
    private val lastEventSentTimes = ConcurrentHashMap<String, MutableMap<FlareZoneEventKey, OffsetDateTime>>()

    fun coordinateEvents(
        flareInspectionTelemetry: FlareInspectionTelemetry,
        analyticsEventingSettingsDTO: AnalyticsEventingSettingsDTO
    ) {
        val lastActiveTimeFrames = currentlyProcessedEventFrames[flareInspectionTelemetry.streamId].orEmpty()
        val currentTimeFramesData = flareInspectionTelemetry.getActiveTimeFramesWithData(
            lastActiveTimeFrames = lastActiveTimeFrames,
            analyticsEventingSettingsDTO = analyticsEventingSettingsDTO
        )
        currentTimeFramesData.dispatchReadyItems(flareInspectionTelemetry.timestamp)

        val currentTimeFramesMap = currentTimeFramesData.associate { it.eventKey to it.timeFrame }
        currentlyProcessedEventFrames[flareInspectionTelemetry.streamId] = currentTimeFramesMap

        val removedTimeFrames = (lastActiveTimeFrames.orEmpty() - currentTimeFramesMap.keys).values
        removedTimeFrames.forEach { handleEndedDetection(it, flareInspectionTelemetry) }
    }

    private fun FlareInspectionTelemetry.getActiveTimeFramesWithData(
        lastActiveTimeFrames: Map<FlareZoneEventKey, FlareEventTimeFrame>,
        analyticsEventingSettingsDTO: AnalyticsEventingSettingsDTO
    ) = monitoringZones.flatMap { (zoneId, zoneValue) ->
        sequence {
            fun createTimeFrame() = FlareEventTimeFrame(
                streamId = streamId,
                deadTimeEnd = timestamp + analyticsEventingSettingsDTO.delayTimeSeconds.seconds,
                nextEventCooldownSeconds = analyticsEventingSettingsDTO.alarmingSettings.nextEventCooldownSeconds
            )

            if (zoneValue.fire.status == TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED) {
                val key = FlareZoneEventKey(zoneId = zoneId, eventType = FlareInspectionEventType.FIRE_NOT_DETECTED)
                val timeFrame = lastActiveTimeFrames[key] ?: createTimeFrame()
                yield(TimeFrameWithData(key, timeFrame, zoneValue.fire))
            }
            if (zoneValue.smoke.status == TelemetryFlareInspectionFireSmokeStatus.DETECTED) {
                val key = FlareZoneEventKey(zoneId = zoneId, eventType = FlareInspectionEventType.SMOKE_DETECTED)
                val timeFrame = lastActiveTimeFrames[key] ?: createTimeFrame()
                yield(TimeFrameWithData(eventKey = key, timeFrame = timeFrame, fireSmokeValue = zoneValue.smoke))
            }
        }
    }

    private fun handleEndedDetection(timeFrame: FlareEventTimeFrame, telemetry: FlareInspectionTelemetry) {
        if (!timeFrame.dispatched) return
        val eventData = AlarmingEventData.Ended(
            alarmId = timeFrame.alarmId,
            streamId = timeFrame.streamId,
            endTimestamp = telemetry.timestamp
        )
        logger.info { "Notifying about Flare Inspection alarm ended for alarmID: ${timeFrame.alarmId}" }
        alarmEndedProcessors.forEach { it.processEvent(eventData) }
    }

    override fun disableAlarmingForStream(streamId: String) {
        currentlyProcessedEventFrames.remove(streamId)
        lastEventSentTimes.remove(streamId)
    }

    private data class TimeFrameWithData(
        val eventKey: FlareZoneEventKey,
        val timeFrame: FlareEventTimeFrame,
        val fireSmokeValue: TelemetryFlareInspectionFireSmokeValueDTO
    )

    private fun List<TimeFrameWithData>.dispatchReadyItems(telemetryTimestamp: OffsetDateTime) {
        forEach {
            if (it.timeFrame.isReadyForDispatch(it.eventKey, telemetryTimestamp)) {
                processEvent(
                    eventData = it.toEventData(telemetryTimestamp),
                    telemetryTimestamp = telemetryTimestamp,
                    flareZoneEventKey = it.eventKey
                )
                it.timeFrame.dispatched = true
            }
        }
    }

    private fun TimeFrameWithData.toEventData(telemetryTimestamp: OffsetDateTime) = FlareInspectionEventData(
        alarmId = timeFrame.alarmId,
        state = when (timeFrame.dispatched) {
            true -> ActiveAlarmingEventState.CONTINUED
            false -> ActiveAlarmingEventState.NEW
        },
        streamId = timeFrame.streamId,
        zoneId = eventKey.zoneId,
        detectionBox = fireSmokeValue.bbox?.toBoundingBox(),
        detectionConfidence = fireSmokeValue.confidence.toOutputBigDecimal(),
        eventType = eventKey.eventType,
        timestamp = telemetryTimestamp
    )

    private fun FlareEventTimeFrame.isReadyForDispatch(
        eventKey: FlareZoneEventKey,
        telemetryTimestamp: OffsetDateTime
    ) = hasDeadTimeElapsed(telemetryTimestamp) && hasCooldownElapsed(telemetryTimestamp, eventKey)

    private fun processEvent(
        eventData: FlareInspectionEventData,
        telemetryTimestamp: OffsetDateTime,
        flareZoneEventKey: FlareZoneEventKey
    ) {
        logger.info {
            "Processing ${eventData.eventType} detection event for stream [ ${eventData.streamId} ], " +
                "event's telemetry timestamp: $telemetryTimestamp,"
        }
        eventProcessors.forEach { it.processEvent(eventData) }
        val lastEventSentTimesForStream = lastEventSentTimes.getOrPut(eventData.streamId) { HashMap() }
        lastEventSentTimesForStream[flareZoneEventKey] = telemetryTimestamp
    }

    private class FlareEventTimeFrame(
        val streamId: String,
        val deadTimeEnd: OffsetDateTime,
        val nextEventCooldownSeconds: Int
    ) {
        val alarmId = UUID.randomUUID().toString()
        var dispatched = false
    }

    private fun FlareEventTimeFrame.hasCooldownElapsed(
        telemetryTimestamp: OffsetDateTime,
        flareZoneEventKey: FlareZoneEventKey
    ): Boolean {
        val lastEventSentTime = lastEventSentTimes[streamId]?.get(flareZoneEventKey)
        return lastEventSentTime == null ||
            telemetryTimestamp >= lastEventSentTime.plusSeconds(nextEventCooldownSeconds.toLong())
    }

    private fun FlareEventTimeFrame.hasDeadTimeElapsed(telemetryTimestamp: OffsetDateTime) =
        telemetryTimestamp >= deadTimeEnd

    private data class FlareZoneEventKey(val zoneId: String, val eventType: FlareInspectionEventType)
}
