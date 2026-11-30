package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxComputeType
import com.noctuai.commons.enums.VPABoxStatus
import java.util.UUID

data class KafkaVPABoxStart(
    @JsonProperty("appID")
    val appId: UUID,
    val analytics: List<AnalyticsType>? = null,
    val compute: VPABoxComputeType,
    val maxStreams: Int,
    val state: VPABoxStatus
)
