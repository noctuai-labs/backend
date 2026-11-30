package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.utils.merge
import com.noctuai.eventprocessor.extensions.getFallDetectionSettings
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap

private val allowedExponentialSmoothingRange = 0.0f..1.0f

@Service
class FallDetectionSmoothingService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    @Value("\${application.fall-detection.smoothing.exponential-rate}") private val exponentialSmoothingRate: Float
) {
    init {
        require(exponentialSmoothingRate in allowedExponentialSmoothingRange) {
            "Exponential smoothing rate should be in range $allowedExponentialSmoothingRange"
        }
    }

    private val currentFallConfidencesPerStream = ConcurrentHashMap<String, Float>()

    fun processTelemetry(telemetry: FallDetectionTelemetry): FallDetectionSmoothingResult {
        val streamId = telemetry.streamId
        val highestFallConfidence = telemetry.detectedPeople.maxOfOrNull { it.fallConfidence } ?: 0.0f

        val currentFallConfidence = currentFallConfidencesPerStream.merge(streamId, highestFallConfidence) { old ->
            old * exponentialSmoothingRate + (highestFallConfidence * (1 - exponentialSmoothingRate))
        }
        val detectionSettings = analyticsDetectionSettingsCacheService.getFallDetectionSettings(streamId)

        return FallDetectionSmoothingResult(
            currentFallConfidence = currentFallConfidence,
            detectionThreshold = detectionSettings.threshold.toFloat(),
            telemetryTimestamp = telemetry.timestamp
        )
    }
}

data class FallDetectionSmoothingResult(
    val currentFallConfidence: Float,
    val detectionThreshold: Float,
    val telemetryTimestamp: OffsetDateTime
) {
    val isFallDetected = currentFallConfidence >= detectionThreshold
}
