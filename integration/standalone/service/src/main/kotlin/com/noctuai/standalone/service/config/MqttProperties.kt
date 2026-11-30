package com.noctuai.standalone.service.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.mqtt")
data class MqttProperties(
    val server: String,
    val clientId: String,
    val username: String,
    val password: String,
    val QoS: Int,
    val retained: Boolean,
    val persistenceMode: MqttPersistenceMode = MqttPersistenceMode.DEFAULT
)

enum class MqttPersistenceMode { DEFAULT, IN_MEMORY }
