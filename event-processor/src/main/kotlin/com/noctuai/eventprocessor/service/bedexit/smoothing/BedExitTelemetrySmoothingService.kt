package com.noctuai.eventprocessor.service.bedexit.smoothing

import com.noctuai.eventprocessor.config.BedExitSmoothingConfig
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class BedExitTelemetrySmoothingService(
    private val bedExitSmoothingConfig: BedExitSmoothingConfig
) {
    private val telemetriesFramePerStream = ConcurrentHashMap<String, ArrayDeque<BedExitTelemetry>>()

    fun smoothOutBedTelemetry(bedExitTelemetry: BedExitTelemetry): BedExitTelemetry {
        val updatedFrame = updateTelemetriesFrame(bedExitTelemetry)
        return bedExitTelemetry.copy(
            bedsState = updatedFrame.calculateSmoothedStatusForBed() ?: bedExitTelemetry.bedsState
        )
    }

    private fun updateTelemetriesFrame(bedExitTelemetry: BedExitTelemetry) =
        telemetriesFramePerStream
            .getOrPut(bedExitTelemetry.streamId) { ArrayDeque() }
            .apply {
                if (size == bedExitSmoothingConfig.windowSize) removeFirst()
                add(bedExitTelemetry)
            }

    private fun ArrayDeque<BedExitTelemetry>.calculateSmoothedStatusForBed(): TelemetryBedsState? =
        calculateEachStateOccurrences().maxByOrNull { it.value }?.key

    private fun ArrayDeque<BedExitTelemetry>.calculateEachStateOccurrences(): Map<TelemetryBedsState, Int> =
        groupingBy { it.bedsState }.eachCount()
}
