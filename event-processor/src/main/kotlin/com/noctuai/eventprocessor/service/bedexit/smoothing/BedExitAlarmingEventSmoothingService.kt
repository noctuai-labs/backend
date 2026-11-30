package com.noctuai.eventprocessor.service.bedexit.smoothing

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.exception.InvalidTelemetryException
import com.noctuai.eventprocessor.model.bedexit.BedExitEventData
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.service.AlarmingEventService
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.bedexit.BedExitEventSettingsCache
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

@Service
class BedExitAlarmingEventSmoothingService(
    private val bedExitEventSettingsCache: BedExitEventSettingsCache,
    private val eventProcessors: List<EventProcessor<BedExitEventData>>
) : AlarmingEventService {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.BedExit)
    private val telemetryHistory = ConcurrentHashMap<String, TrackedBedsSmoothingWindow>()
    private val currentOccupiedBedsCount = ConcurrentHashMap<String, Int>()
    private val currentUnoccupiedBedsCount = ConcurrentHashMap<String, Int>()

    /**
     * Decrease in number of occupied or unoccupied beds should not cause event sending.
     * This is caused by the fact that smoothing of bed states here is done on different sizes
     * (based on configuration values provided by user) of past telemetries for occupied and unoccupied beds.
     * That is why only increase of beds in certain states is taken into consideration when deciding whether
     * to send event or not. This solution is temporary and as soon as a bed tracker is provided should be replaced.
     */
    fun coordinateBedExitEvents(bedExitTelemetry: BedExitTelemetry) {
        val streamId = bedExitTelemetry.streamId
        val updatedTrackedBedsStateHistory = updatePastTelemetriesWithIncoming(bedExitTelemetry)
        val occupiedIncreased = attemptOccupiedCurrentBedsCountUpdate(streamId, updatedTrackedBedsStateHistory)
        val unoccupiedIncreased = attemptUnoccupiedCurrentBedsCountUpdate(streamId, updatedTrackedBedsStateHistory)
        val newBedExitTelemetry = bedExitTelemetry.copy(
            bedsState = TelemetryBedsState(
                currentOccupiedBedsCount[streamId] ?: calculateEstimatedBedsCount(
                    streamId,
                    updatedTrackedBedsStateHistory.getOccupiedBedCounts()
                ),
                currentUnoccupiedBedsCount[streamId] ?: calculateEstimatedBedsCount(
                    streamId,
                    updatedTrackedBedsStateHistory.getUnoccupiedBedCounts()
                )
            )
        )
        if (occupiedIncreased || unoccupiedIncreased) {
            val eventData = BedExitEventData(
                streamId = streamId,
                telemetry = newBedExitTelemetry
            )
            processEvent(eventData)
        }
    }

    override fun disableAlarmingForStream(streamId: String) {
        telemetryHistory.remove(streamId)
        currentOccupiedBedsCount.remove(streamId)
        currentUnoccupiedBedsCount.remove(streamId)
    }

    private fun attemptUnoccupiedCurrentBedsCountUpdate(
        streamId: String,
        updatedTrackedBedsStateHistory: TrackedBedsSmoothingWindow
    ): Boolean {
        val smoothedUnoccupiedBedsCount = updatedTrackedBedsStateHistory.getUnoccupiedBedCounts().getRoundedAverage()
        val oldUnoccupiedCount = currentUnoccupiedBedsCount[streamId]
        if (updatedTrackedBedsStateHistory.isUnoccupiedFrameSizeSufficient() && smoothedUnoccupiedBedsCount != null) {
            currentUnoccupiedBedsCount[streamId] = smoothedUnoccupiedBedsCount
        }
        return checkIfCountIncreased(oldUnoccupiedCount, currentUnoccupiedBedsCount[streamId])
    }

    private fun attemptOccupiedCurrentBedsCountUpdate(
        streamId: String,
        updatedTrackedBedsStateHistory: TrackedBedsSmoothingWindow
    ): Boolean {
        val smoothedOccupiedBedsCount = updatedTrackedBedsStateHistory.getOccupiedBedCounts().getRoundedAverage()
        val oldOccupiedCount = currentOccupiedBedsCount[streamId]
        if (updatedTrackedBedsStateHistory.isOccupiedFrameSizeSufficient() && smoothedOccupiedBedsCount != null) {
            currentOccupiedBedsCount[streamId] = smoothedOccupiedBedsCount
        }
        return checkIfCountIncreased(oldOccupiedCount, currentOccupiedBedsCount[streamId])
    }

    private fun checkIfCountIncreased(oldCount: Int?, newCount: Int?) = when {
        oldCount == null || newCount == null -> oldCount != newCount
        else -> newCount > oldCount
    }

    private fun processEvent(eventData: BedExitEventData) {
        logger.info { "Processing bed exit event for stream [ ${eventData.streamId} ]" }
        eventProcessors.forEach { it.processEvent(eventData) }
    }

    private fun Sequence<Int>.getRoundedAverage() = if (none()) null else average().roundToInt()

    private fun calculateEstimatedBedsCount(streamId: String, bedCountsSequence: Sequence<Int>?) =
        bedCountsSequence?.getRoundedAverage() ?: throw InvalidTelemetryException(streamId)

    private fun updatePastTelemetriesWithIncoming(bedExitTelemetry: BedExitTelemetry): TrackedBedsSmoothingWindow {
        val pastTelemetriesForStream = telemetryHistory
            .getOrPut(bedExitTelemetry.streamId) {
                TrackedBedsSmoothingWindow(bedExitEventSettingsCache, bedExitTelemetry.streamId)
            }
        val cachedSettings = bedExitEventSettingsCache.getBedExitSettings(bedExitTelemetry.streamId)
        pastTelemetriesForStream.add(bedExitTelemetry)
        pastTelemetriesForStream.alignWindowsSizeWithCurrentSettings(cachedSettings)
        return pastTelemetriesForStream
    }
}
