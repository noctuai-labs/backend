package com.noctuai.eventprocessor.service.ppe

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.extensions.getPPEDetectionSettings
import com.noctuai.eventprocessor.extensions.toBoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

@Service
class PPEAlarmingEventService(
    private val eventProcessors: List<EventProcessor<PPEEventData>>,
    private val alarmEndedProcessors: List<EventProcessor<AlarmingEventData.Ended>>,
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService
) : AlarmingEventService {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.PPE)

    private val lastEventSentTimes = ConcurrentHashMap<PPESentEventKey, OffsetDateTime>()
    private val currentlyProcessedItems = ConcurrentHashMap<String, Map<PPEMissingItem, PPEEventTimeFrame>>()

    fun processPPETelemetry(ppeTelemetry: PPETelemetry, eventingSettings: AnalyticsEventingSettingsDTO) {
        val detectionSettings = analyticsDetectionSettingsCacheService.getPPEDetectionSettings(ppeTelemetry.streamId)
        val oldTimeFramesPerItem = currentlyProcessedItems[ppeTelemetry.streamId].orEmpty()

        val newTimeFramesPerItem = getMissingItemsFromTelemetry(ppeTelemetry)
            .filter { it.itemType in detectionSettings.trackedItems }
            .associateWith { item ->
                oldTimeFramesPerItem[item] ?: createTimeFrame(ppeTelemetry.timestamp, eventingSettings)
            }
        newTimeFramesPerItem.dispatchReadyItems(ppeTelemetry)
        currentlyProcessedItems[ppeTelemetry.streamId] = newTimeFramesPerItem

        val removedTimeFrames = (oldTimeFramesPerItem - newTimeFramesPerItem.keys).values
        removedTimeFrames.forEach { handleEndedDetection(it, ppeTelemetry) }
    }

    private fun Map<PPEMissingItem, PPEEventTimeFrame>.dispatchReadyItems(ppeTelemetry: PPETelemetry) {
        forEach { (missingItem, timeFrame) ->
            if (timeFrame.isReadyForDispatch(missingItem, ppeTelemetry)) {
                processEvent(ppeTelemetry = ppeTelemetry, ppeMissingItem = missingItem, timeFrame = timeFrame)
            }
        }
    }

    private fun handleEndedDetection(
        timeFrame: PPEEventTimeFrame,
        telemetry: PPETelemetry
    ) {
        if (!timeFrame.dispatched) return
        val eventData = AlarmingEventData.Ended(
            alarmId = timeFrame.alarmId,
            streamId = telemetry.streamId,
            endTimestamp = telemetry.timestamp
        )
        logger.info { "Notifying about PPE alarm ended for alarmID: ${timeFrame.alarmId}" }
        alarmEndedProcessors.forEach { it.processEvent(eventData) }
    }

    override fun disableAlarmingForStream(streamId: String) {
        currentlyProcessedItems.remove(streamId)
        lastEventSentTimes.keys.removeAll { it.streamId == streamId }
    }

    private fun getMissingItemsFromTelemetry(ppeTelemetry: PPETelemetry) =
        ppeTelemetry.people.flatMap { person ->
            sequence {
                if (person.vest.status == TelemetryPPEStatus.NOT_DETECTED) {
                    yield(PPEMissingItem(person.id, PPETrackedItem.VEST))
                }

                if (person.hardHat.status == TelemetryPPEStatus.NOT_DETECTED) {
                    yield(PPEMissingItem(person.id, PPETrackedItem.HARD_HAT))
                }
            }
        }

    private fun createTimeFrame(
        telemetryTimestamp: OffsetDateTime,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) = PPEEventTimeFrame(
        deadTimeEnd = telemetryTimestamp + eventingSettings.delayTimeSeconds.seconds,
        nextEventCooldownSeconds = eventingSettings.alarmingSettings.nextEventCooldownSeconds
    )

    private fun PPEEventTimeFrame.isReadyForDispatch(
        missingItem: PPEMissingItem,
        ppeTelemetry: PPETelemetry
    ) = hasDeadTimeElapsed(ppeTelemetry.timestamp) && hasCooldownElapsed(missingItem, ppeTelemetry)

    private fun processEvent(
        ppeTelemetry: PPETelemetry,
        ppeMissingItem: PPEMissingItem,
        timeFrame: PPEEventTimeFrame
    ) {
        val eventData = createPPEEventData(
            ppeTelemetry = ppeTelemetry,
            ppeItem = ppeMissingItem,
            timeFrame = timeFrame
        )
        logger.info {
            "Processing PPE event for stream [${eventData.streamId}], " +
                "event's telemetry timestamp ${eventData.telemetryTimestamp}"
        }
        eventProcessors.forEach { it.processEvent(eventData) }
        lastEventSentTimes[PPESentEventKey(eventData.streamId, ppeMissingItem)] = ppeTelemetry.timestamp
        timeFrame.dispatched = true
    }

    private fun createPPEEventData(
        ppeTelemetry: PPETelemetry,
        ppeItem: PPEMissingItem,
        timeFrame: PPEEventTimeFrame
    ): PPEEventData {
        val personData = ppeTelemetry.people.first { it.id == ppeItem.personId }
        return PPEEventData(
            alarmId = timeFrame.alarmId,
            state = when (timeFrame.dispatched) {
                true -> ActiveAlarmingEventState.CONTINUED
                false -> ActiveAlarmingEventState.NEW
            },
            streamId = ppeTelemetry.streamId,
            missingItemType = ppeItem.itemType,
            personId = ppeItem.personId.toString(),
            detectionBox = personData.bbox.toBoundingBox(),
            personDetectionConfidence = personData.detectionConfidence,
            itemDetectionConfidence = personData.itemForType(ppeItem.itemType).detectionConfidence,
            telemetryTimestamp = ppeTelemetry.timestamp
        )
    }

    private fun PPEEventTimeFrame.hasDeadTimeElapsed(telemetryTimestamp: OffsetDateTime) =
        telemetryTimestamp >= deadTimeEnd

    private fun PPEEventTimeFrame.hasCooldownElapsed(
        ppeMissingItem: PPEMissingItem,
        ppeTelemetry: PPETelemetry
    ): Boolean {
        val lastEventSentTime = lastEventSentTimes[PPESentEventKey(ppeTelemetry.streamId, ppeMissingItem)]
        return lastEventSentTime == null ||
            ppeTelemetry.timestamp >= lastEventSentTime + nextEventCooldownSeconds.seconds
    }

    private fun TelemetryPPEPersonDTO.itemForType(ppeTrackedItem: PPETrackedItem) = when (ppeTrackedItem) {
        PPETrackedItem.VEST -> vest
        PPETrackedItem.HARD_HAT -> hardHat
    }

    private data class PPEMissingItem(
        val personId: Long,
        val itemType: PPETrackedItem
    )

    private data class PPESentEventKey(
        val streamId: String,
        val ppeMissingItem: PPEMissingItem
    )

    private class PPEEventTimeFrame(
        val deadTimeEnd: OffsetDateTime,
        val nextEventCooldownSeconds: Int
    ) {
        val alarmId = UUID.randomUUID().toString()
        var dispatched = false
    }
}
