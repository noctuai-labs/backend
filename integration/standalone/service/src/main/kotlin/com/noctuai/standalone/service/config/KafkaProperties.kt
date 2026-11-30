package com.noctuai.standalone.service.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.kafka")
data class KafkaProperties(
    val bootstrapServers: String,
    val consumer: KafkaConsumerProperties
) {
    class KafkaConsumerProperties(
        val groupId: String,
        val autoOffsetReset: KafkaAutoOffsetReset = KafkaAutoOffsetReset.LATEST
    )
}

enum class KafkaAutoOffsetReset(val configValue: String) {
    EARLIEST("earliest"),
    LATEST("latest"),
    NONE("none")
}
