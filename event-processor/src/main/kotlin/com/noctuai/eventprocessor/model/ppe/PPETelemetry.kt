package com.noctuai.eventprocessor.model.ppe

import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import java.time.OffsetDateTime

data class PPETelemetry(
    val streamId: String,
    val people: List<TelemetryPPEPersonDTO>,
    val timestamp: OffsetDateTime
)
