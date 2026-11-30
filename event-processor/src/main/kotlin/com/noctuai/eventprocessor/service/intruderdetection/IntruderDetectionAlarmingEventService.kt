package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

@Service
class IntruderDetectionAlarmingEventService(
    private val eventProcessors: List<EventProcessor<IntruderDetectionEventData>>,
    private val alarmEndedProcessors: List<EventProcessor<AlarmingEventData.Ended>>
) : AlarmingEventService {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.IntruderDetection)
    private val logger = KotlinLogging.logger { }
    private val lastEventSentTimes = ConcurrentHashMap<String, OffsetDateTime>()
    private val currentlyProcessedEventsPerStream = ConcurrentHashMap<String, IntruderDetectionTimeFrame>()

    fun processTelemetry(
        telemetry: IntruderDetectionTelemetry,
        smoothingResult: IntruderDetectionSmoothingResult,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) {
        if (!smoothingResult.isIntrusionDetected) {
            handleNoDetection(telemetry)
            return
        }
        val eventTimeFrame = currentlyProcessedEventsPerStream.getOrPut(telemetry.streamId) {
            createEventTimeFrame(telemetry, eventingSettings)
        }
        processTimeFrameWithNewTelemetry(
            eventTimeFrame = eventTimeFrame,
            telemetry = telemetry,
            smoothingResult = smoothingResult
        )
    }

    private fun processTimeFrameWithNewTelemetry(
        eventTimeFrame: IntruderDetectionTimeFrame,
        telemetry: IntruderDetectionTelemetry,
        smoothingResult: IntruderDetectionSmoothingResult
    ) {
        if (
            eventTimeFrame.hasDeadTimeElapsed(telemetry.timestamp) &&
            eventTimeFrame.hasCooldownElapsed(telemetry.timestamp)
        ) {
            val eventDataToProcess = IntruderDetectionEventData(
                alarmId = eventTimeFrame.alarmId,
                state = when (eventTimeFrame.dispatched) {
                    true -> ActiveAlarmingEventState.CONTINUED
                    false -> ActiveAlarmingEventState.NEW
                },
                streamId = telemetry.streamId,
                timestamp = telemetry.timestamp,
                smoothingResult = smoothingResult
            )
            processEvent(eventDataToProcess)
            eventTimeFrame.dispatched = true
        }
    }

    private fun handleNoDetection(telemetry: IntruderDetectionTelemetry) {
        val removedTimeFrame = currentlyProcessedEventsPerStream.remove(telemetry.streamId)
        if (removedTimeFrame?.dispatched != true) return
        val eventData = AlarmingEventData.Ended(
            alarmId = removedTimeFrame.alarmId,
            streamId = removedTimeFrame.streamId,
            endTimestamp = telemetry.timestamp
        )
        logger.info { "Notifying about Intruder Detection alarm ended for alarmID: ${removedTimeFrame.alarmId}" }
        alarmEndedProcessors.forEach { it.processEvent(eventData) }
    }

    private fun createEventTimeFrame(
        telemetry: IntruderDetectionTelemetry,
        eventingSettings: AnalyticsEventingSettingsDTO
    ): IntruderDetectionTimeFrame = IntruderDetectionTimeFrame(
        streamId = telemetry.streamId,
        deadTimeEnd = telemetry.timestamp + eventingSettings.delayTimeSeconds.seconds,
        nextEventCooldownSeconds = eventingSettings.alarmingSettings.nextEventCooldownSeconds
    )

    private fun processEvent(eventData: IntruderDetectionEventData) {
        logger.info {
            "Processing intruder detection event for stream [ ${eventData.streamId} ], " +
                "event's telemetry timestamp: ${eventData.timestamp},"
        }
        eventProcessors.forEach { it.processEvent(eventData) }
        lastEventSentTimes[eventData.streamId] = eventData.timestamp
    }

    override fun disableAlarmingForStream(streamId: String) {
        currentlyProcessedEventsPerStream.remove(streamId)
        lastEventSentTimes.remove(streamId)
    }

    private class IntruderDetectionTimeFrame(
        val streamId: String,
        val deadTimeEnd: OffsetDateTime,
        val nextEventCooldownSeconds: Int
    ) {
        val alarmId = UUID.randomUUID().toString()
        var dispatched = false
    }

    private fun IntruderDetectionTimeFrame.hasCooldownElapsed(telemetryTimestamp: OffsetDateTime): Boolean {
        val lastEventSendTime = lastEventSentTimes[streamId]
        return lastEventSendTime == null || telemetryTimestamp >= lastEventSendTime + nextEventCooldownSeconds.seconds
    }

    private fun IntruderDetectionTimeFrame.hasDeadTimeElapsed(telemetryTimestamp: OffsetDateTime) =
        telemetryTimestamp >= deadTimeEnd
}
