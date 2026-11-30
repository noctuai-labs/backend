package com.noctuai.commons.dto.telemetry

data class TelemetryBoundingBoxDTO(
    val topLeft: TelemetryPointDTO,
    val bottomRight: TelemetryPointDTO
)
