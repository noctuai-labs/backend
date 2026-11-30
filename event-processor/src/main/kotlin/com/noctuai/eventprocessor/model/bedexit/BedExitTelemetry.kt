package com.noctuai.eventprocessor.model.bedexit

import com.noctuai.commons.dto.telemetry.TelemetryDTO

data class BedExitTelemetry(
    val streamId: String,
    val bedsState: TelemetryBedsState,
    val telemetryData: TelemetryDTO
)
