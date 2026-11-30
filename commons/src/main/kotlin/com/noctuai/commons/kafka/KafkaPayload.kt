package com.noctuai.commons.kafka

data class KafkaPayload<T>(
    val message: KafkaMessage<T>,
    val signature: String?
)
