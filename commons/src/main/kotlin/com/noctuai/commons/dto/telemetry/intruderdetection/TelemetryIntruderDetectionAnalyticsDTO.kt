package com.noctuai.commons.dto.telemetry.intruderdetection

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.math.BigDecimal

data class TelemetryIntruderDetectionAnalyticsDTO(
    val settings: TelemetryIntruderDetectionSettingsDTO,
    val value: TelemetryIntruderDetectionValueDTO
)

data class TelemetryIntruderDetectionSettingsDTO(
    val intruderDetectionThreshold: BigDecimal
)

data class TelemetryIntruderDetectionValueDTO(
    val intruders: List<TelemetryIntruderDetectionIntruderDTO>,
    val others: List<TelemetryIntruderDetectionIntruderDTO>
)

data class TelemetryIntruderDetectionIntruderDTO(
    val detectionConfidence: Float,
    val bbox: TelemetryBoundingBoxDTO
)
