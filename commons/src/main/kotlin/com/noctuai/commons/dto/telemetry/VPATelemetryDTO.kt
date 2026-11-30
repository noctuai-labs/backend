package com.noctuai.commons.dto.telemetry

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.OffsetDateTime

data class VPATelemetryDTO(
    @JsonProperty("streamID")
    val vpaStreamId: String,

    val analytics: TelemetryAnalyticsDTO,
    val timestamp: OffsetDateTime
)
