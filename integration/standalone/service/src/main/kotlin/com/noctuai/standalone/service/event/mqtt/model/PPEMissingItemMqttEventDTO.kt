package com.noctuai.standalone.service.event.mqtt.model

import com.noctuai.commons.dto.BoundingBoxDTO
import com.noctuai.commons.enums.PPETrackedItem
import java.math.BigDecimal
import java.time.OffsetDateTime

data class PPEMissingItemMqttEventDTO(
    val streamName: String,
    val missingItemType: PPETrackedItem,
    val personId: String,
    val detectionBox: BoundingBoxDTO,
    val personDetectionConfidence: BigDecimal,
    val itemDetectionConfidence: BigDecimal,
    val timestamp: OffsetDateTime
)
