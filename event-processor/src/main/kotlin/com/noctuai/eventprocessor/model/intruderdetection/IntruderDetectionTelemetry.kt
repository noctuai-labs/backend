package com.noctuai.eventprocessor.model.intruderdetection

import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionIntruderDTO
import java.time.OffsetDateTime

data class IntruderDetectionTelemetry(
    val streamId: String,
    val timestamp: OffsetDateTime,
    val intruders: List<TelemetryIntruderDetectionIntruderDTO>,
    val numberOfPeopleOnFrame: Int
)
