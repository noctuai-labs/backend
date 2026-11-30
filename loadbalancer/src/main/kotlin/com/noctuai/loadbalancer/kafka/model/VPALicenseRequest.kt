package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class VPALicenseRequest(
    @JsonProperty("appID") val appId: UUID,
    @JsonProperty("requestID") val requestId: String
)
