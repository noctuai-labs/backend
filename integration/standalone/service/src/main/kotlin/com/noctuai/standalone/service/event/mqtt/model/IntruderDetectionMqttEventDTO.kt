package com.noctuai.standalone.service.event.mqtt.model

import java.math.BigDecimal
import java.time.OffsetDateTime

data class IntruderDetectionMqttEventDTO(
    val streamId: String,
    val streamName: String,
    val timestamp: OffsetDateTime,
    val detectionConfidence: BigDecimal,
    val intruderDetectionThreshold: BigDecimal
)
