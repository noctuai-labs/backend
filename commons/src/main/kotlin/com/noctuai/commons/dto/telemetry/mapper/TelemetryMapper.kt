package com.noctuai.commons.dto.telemetry.mapper

import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO

fun VPATelemetryDTO.toTelemetryDTO(streamId: String) = TelemetryDTO(
    streamId = streamId,
    analytics = analytics,
    timestamp = timestamp
)
