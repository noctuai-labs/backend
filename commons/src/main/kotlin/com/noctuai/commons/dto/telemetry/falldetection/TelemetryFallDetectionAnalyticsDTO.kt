package com.noctuai.commons.dto.telemetry.falldetection

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.math.BigDecimal

data class TelemetryFallDetectionAnalyticsDTO(
    val value: TelemetryFallDetectionValueDTO,
    val settings: TelemetryFallDetectionSettingsDTO? = null
)

data class TelemetryFallDetectionPersonDTO(
    val id: Long,
    val bbox: TelemetryBoundingBoxDTO,
    val detectionConfidence: Float,
    val fallConfidence: Float,
    val posture: TelemetryFallDetectionPostureType
)

enum class TelemetryFallDetectionPostureType { FALLEN, NOT_FALLEN }

data class TelemetryFallDetectionSettingsDTO(
    val detectionThreshold: BigDecimal,
    val fallThreshold: BigDecimal
)

data class TelemetryFallDetectionValueDTO(
    val people: List<TelemetryFallDetectionPersonDTO>
)
