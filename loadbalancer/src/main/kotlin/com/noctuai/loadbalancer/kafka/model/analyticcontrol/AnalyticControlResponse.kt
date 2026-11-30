package com.noctuai.loadbalancer.kafka.model.analyticcontrol

import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class AnalyticControlResponse(
    @JsonProperty("appID") val appId: UUID,
    @JsonProperty("requestID") val requestId: String,
    val status: AnalyticControlResponseStatus,
    val details: String?
)

enum class AnalyticControlResponseStatus {
    OK,

    @JsonProperty("CannotChangeStreamSource")
    CANNOT_CHANGE_STREAM_SOURCE,

    @JsonProperty("InvalidAnalyticsRequested")
    INVALID_ANALYTICS_REQUESTED
}
