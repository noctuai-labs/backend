package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.commons.enums.AnalyticsType
import java.util.UUID

data class VPALicenseResponse(
    @JsonProperty("appID") val appId: UUID,
    @JsonProperty("requestID") val requestId: String,
    val enabledAnalytics: List<AnalyticsType>
)
