package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class KafkaPoisonPill(
    @JsonProperty("appID")
    val appId: UUID,

    val details: String
)
