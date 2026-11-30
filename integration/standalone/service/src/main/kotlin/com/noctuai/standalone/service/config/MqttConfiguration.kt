package com.noctuai.standalone.service.config

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.annotation.PreDestroy
import org.eclipse.paho.client.mqttv3.IMqttClient
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.eclipse.paho.client.mqttv3.persist.MqttDefaultFilePersistence
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component

@Configuration
class MqttConfiguration(
    private val mqttProperties: MqttProperties
) {
    @Bean
    fun mqttClient(): IMqttClient {
        val options = MqttConnectOptions().apply {
            userName = mqttProperties.username
            password = mqttProperties.password.toCharArray()
        }
        val persistence = when (mqttProperties.persistenceMode) {
            MqttPersistenceMode.DEFAULT -> MqttDefaultFilePersistence()
            MqttPersistenceMode.IN_MEMORY -> MemoryPersistence()
        }
        return MqttClient(mqttProperties.server, mqttProperties.clientId, persistence).apply {
            connect(options)
        }
    }
}

@Component
class PreConfiguredMqttClient(
    private val objectMapper: ObjectMapper,
    private val mqttProperties: MqttProperties,
    private val originalClient: IMqttClient
) {

    fun publishUsingDefaultConfig(topic: String, message: Any) {
        originalClient.publish(
            topic,
            objectMapper.writeValueAsBytes(message),
            mqttProperties.QoS,
            mqttProperties.retained
        )
    }

    @PreDestroy
    protected fun onDestroy() {
        originalClient.disconnect()
    }
}
