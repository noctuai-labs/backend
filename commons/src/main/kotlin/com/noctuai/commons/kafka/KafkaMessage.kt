package com.noctuai.commons.kafka

import java.time.OffsetDateTime
import java.util.UUID

data class KafkaMessage<T>(
    val timestamp: OffsetDateTime,
    val system: String,
    val uuid: UUID?,
    val payload: T
)
