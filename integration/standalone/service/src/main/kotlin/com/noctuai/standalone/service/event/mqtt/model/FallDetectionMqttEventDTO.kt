package com.noctuai.standalone.service.event.mqtt.model

import java.math.BigDecimal
import java.time.OffsetDateTime

data class FallDetectionMqttEventDTO(
    val streamId: String,
    val streamName: String,
    val fallThreshold: BigDecimal,
    val isFallDetected: Boolean,
    val fallConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int,
    val timestamp: OffsetDateTime
)
