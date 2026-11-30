package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.commons.utils.merge
import com.noctuai.eventprocessor.extensions.getIntruderDetectionSettings
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

private val allowedExponentialSmoothingRange = 0.0f..1.0f

@Service
class IntruderDetectionSmoothingService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    @Value("\${application.intruder-detection.smoothing.exponential-rate}") private val exponentialSmoothingRate: Float
) {
    init {
        require(exponentialSmoothingRate in allowedExponentialSmoothingRange) {
            "Exponential smoothing rate should be in range $allowedExponentialSmoothingRange"
        }
    }

    private val currentConfidencesPerStream = ConcurrentHashMap<String, Float>()

    fun processTelemetry(telemetry: IntruderDetectionTelemetry): IntruderDetectionSmoothingResult {
        val highestConfidence = telemetry.intruders.maxOfOrNull { it.detectionConfidence } ?: 0.0f

        val currentConfidence = currentConfidencesPerStream.merge(telemetry.streamId, highestConfidence) { old ->
            old * exponentialSmoothingRate + (highestConfidence * (1 - exponentialSmoothingRate))
        }
        val detectionSettings = analyticsDetectionSettingsCacheService.getIntruderDetectionSettings(telemetry.streamId)

        return IntruderDetectionSmoothingResult(
            detectionConfidence = currentConfidence,
            detectionThreshold = detectionSettings.intruderDetectionThreshold.toFloat()
        )
    }
}

data class IntruderDetectionSmoothingResult(
    val detectionConfidence: Float,
    val detectionThreshold: Float
) {
    val isIntrusionDetected = detectionConfidence >= detectionThreshold
}
