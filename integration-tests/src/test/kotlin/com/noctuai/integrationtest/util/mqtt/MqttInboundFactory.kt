package com.noctuai.integrationtest.util.mqtt

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.integration.dsl.IntegrationFlow
import org.springframework.integration.dsl.context.IntegrationFlowContext
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter
import org.springframework.messaging.Message
import org.springframework.messaging.MessageHandler
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class MqttInboundFactory(
    @Value("\${application.mqtt.server}") private val mqttUrl: String,
    private val objectMapper: ObjectMapper,
    private val integrationFlowContext: IntegrationFlowContext
) {
    fun <T : Any> registerMqttListener(topic: String, payloadTypeRef: TypeReference<T>, handler: (T) -> Unit) {
        integrationFlowContext.registration(
            createIntegrationFlow(topic, payloadTypeRef, handler)
        ).register()
    }

    private fun <T : Any> createIntegrationFlow(
        topic: String,
        payloadTypeRef: TypeReference<T>,
        handler: (T) -> Unit
    ) = IntegrationFlow.from(
        MqttPahoMessageDrivenChannelAdapter(
            mqttUrl,
            "test-$topic-clientId-${UUID.randomUUID()}",
            topic
        )
    ).handle(
        MessageHandler {
            handler(it.readTypedPayload(payloadTypeRef))
        }
    ).get()

    private fun <T : Any> Message<*>.readTypedPayload(payloadTypeRef: TypeReference<T>): T =
        when (val localPayload = payload) {
            is String -> objectMapper.readValue(localPayload, payloadTypeRef)
            is ByteArray -> objectMapper.readValue(localPayload, payloadTypeRef)
            else -> error("Unsupported json input: $localPayload")
        }
}
