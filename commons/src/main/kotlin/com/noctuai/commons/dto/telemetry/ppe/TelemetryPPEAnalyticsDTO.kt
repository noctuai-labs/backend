package com.noctuai.commons.dto.telemetry.ppe

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.math.BigDecimal

data class TelemetryPPEAnalyticsDTO(
    val value: TelemetryPPEValueDTO,
    val settings: TelemetryPPESettingsDTO? = null
)

data class TelemetryPPEItemDTO(
    val status: TelemetryPPEStatus,
    val detectionConfidence: Float
)

data class TelemetryPPEPersonDTO(
    val id: Long,
    val bbox: TelemetryBoundingBoxDTO,
    val detectionConfidence: Float,
    val hardHat: TelemetryPPEItemDTO,
    val vest: TelemetryPPEItemDTO
)

data class TelemetryPPESettingsDTO(
    val personDetectionThreshold: BigDecimal,
    val hatThreshold: BigDecimal,
    val vestThreshold: BigDecimal
)

enum class TelemetryPPEStatus { DETECTED, NOT_DETECTED }

data class TelemetryPPEValueDTO(
    val people: List<TelemetryPPEPersonDTO>
)
