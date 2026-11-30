package com.noctuai.loadbalancer.kafka.model

import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class KafkaStreamStatus(
    @JsonProperty("appID") val appId: UUID,
    @JsonProperty("streamID") val vpaStreamId: String,
    val status: VpaStreamStatus
)

enum class VpaStreamStatus {
    CONNECTING,
    CONNECTED,
    REMOVED
}
