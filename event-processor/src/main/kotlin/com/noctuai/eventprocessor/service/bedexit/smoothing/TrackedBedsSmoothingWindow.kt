package com.noctuai.eventprocessor.service.bedexit.smoothing

import com.noctuai.commons.dto.event.BedExitEventSettingsDTO
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.service.bedexit.BedExitEventSettingsCache
import java.time.OffsetDateTime
import kotlin.math.max

private const val MIN_TELEMETRIES_COUNT_PER_SECOND = 3

private const val EVENT_SMOOTHING_WINDOW_MODIFIER = 2

class TrackedBedsSmoothingWindow(
    private val bedExitEventSettingsCache: BedExitEventSettingsCache,
    private val streamId: String,
    private val smoothingWindow: MutableList<BedExitTelemetry> = mutableListOf()
) : MutableList<BedExitTelemetry> by smoothingWindow {

    fun getOccupiedBedCounts() =
        getForTimeFrame(bedExitEventSettingsCache.getBedExitSettings(streamId).minBedEnterSeconds)
            .map { it.bedsState.occupiedBedsCount }

    fun getUnoccupiedBedCounts() =
        getForTimeFrame(bedExitEventSettingsCache.getBedExitSettings(streamId).minBedExitSeconds)
            .map { it.bedsState.unoccupiedBedsCount }

    fun isOccupiedFrameSizeSufficient() =
        isWindowForTimeFrameSufficient(bedExitEventSettingsCache.getBedExitSettings(streamId).minBedEnterSeconds)

    fun isUnoccupiedFrameSizeSufficient() =
        isWindowForTimeFrameSufficient(bedExitEventSettingsCache.getBedExitSettings(streamId).minBedExitSeconds)

    private fun getForTimeFrame(timeFrameSeconds: Int) = smoothingWindow.asSequence()
        .filter { !it.isOutsideSmoothingTimeWindow(timeFrameSeconds) }

    fun alignWindowsSizeWithCurrentSettings(cachedSettings: BedExitEventSettingsDTO) {
        val timeToTrimBefore = max(cachedSettings.minBedExitSeconds, cachedSettings.minBedEnterSeconds)
        smoothingWindow.removeIf { it.isOutsideSmoothingTimeWindow(timeToTrimBefore) }
    }

    private fun isWindowForTimeFrameSufficient(minTimeBoundary: Int) =
        getForTimeFrame(minTimeBoundary).count() >= MIN_TELEMETRIES_COUNT_PER_SECOND *
            calculateSmoothingWindowSize(minTimeBoundary)

    private fun calculateSmoothingWindowSize(minTimeBoundary: Int) = minTimeBoundary * EVENT_SMOOTHING_WINDOW_MODIFIER

    private fun BedExitTelemetry.isOutsideSmoothingTimeWindow(timeBoundaryInSeconds: Int) =
        telemetryData.timestamp.isBefore(
            OffsetDateTime.now().minusSeconds(calculateSmoothingWindowSize(timeBoundaryInSeconds).toLong())
        )
}
