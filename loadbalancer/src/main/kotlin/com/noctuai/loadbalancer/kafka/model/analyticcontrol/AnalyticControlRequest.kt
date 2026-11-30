package com.noctuai.loadbalancer.kafka.model.analyticcontrol

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.loadbalancer.kafka.model.settings.AnalyticsSettingsMap
import java.util.UUID

private typealias VpaStreamId = String

data class AnalyticControlRequest(
    @JsonProperty("appID") val appId: UUID,
    @JsonProperty("requestID") val requestId: String,
    val streams: Map<VpaStreamId, AnalyticControlStreamData>
)

data class AnalyticControlStreamData(
    val stream: SimpleStreamData,
    val analytics: AnalyticsSettingsMap
)

data class SimpleStreamData(
    val uri: String
)
