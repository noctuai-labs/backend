package com.noctuai.commons.dto.telemetry.bedexit

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.math.BigDecimal

data class TelemetryBedExitAnalyticsDTO(
    val value: TelemetryBedExitValueDTO,
    val settings: TelemetryBedExitSettingsDTO? = null
)

data class TelemetryBedExitDetectionDTO(
    val id: Long,
    val bbox: TelemetryBoundingBoxDTO,
    val detectionConfidence: Float
)

data class TelemetryBedExitSettingsDTO(
    val bedDetectionThreshold: BigDecimal,
    val headDetectionThreshold: BigDecimal,
    val personDetectionThreshold: BigDecimal
)

data class TelemetryBedExitValueDTO(
    val beds: List<TelemetryBedExitDetectionDTO>,
    val heads: List<TelemetryBedExitDetectionDTO>,
    val people: List<TelemetryBedExitDetectionDTO>
)
