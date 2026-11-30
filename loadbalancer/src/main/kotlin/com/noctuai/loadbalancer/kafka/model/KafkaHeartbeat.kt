package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.commons.enums.AnalyticsType
import java.util.UUID

data class KafkaHeartbeat(
    @JsonProperty("appID")
    val appId: UUID,

    val streams: Map<String, List<AnalyticsType>>? = null
)
