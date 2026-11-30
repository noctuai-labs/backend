package com.noctuai.commons.dto.telemetry

import java.time.OffsetDateTime

data class TelemetryDTO(
    val streamId: String,
    val analytics: TelemetryAnalyticsDTO,
    val timestamp: OffsetDateTime
)
