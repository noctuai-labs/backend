package com.noctuai.integrationtest.util.mqtt

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.module.kotlin.jacksonTypeRef
import com.noctuai.commons.utils.copyToList
import com.noctuai.integrationtest.setup.TestSetup
import org.springframework.stereotype.Component

@Component
class MqttConsumerFactory(
    private val mqttInboundFactory: MqttInboundFactory
) : TestSetup {
    private val events = mutableMapOf<MqttConsumer<*>, MutableList<*>>()

    override fun afterEach() {
        events.values.forEach { it.clear() }
    }

    fun <T : Any> createConsumer(topic: String, payloadTypeRef: TypeReference<T>): MqttConsumer<T> {
        val eventHolder = MqttConsumer<T>()
        val eventsList = mutableListOf<T>().also { events[eventHolder] = it }
        mqttInboundFactory.registerMqttListener(topic, payloadTypeRef) {
            eventsList += it
        }
        return eventHolder
    }

    inner class MqttConsumer<T> {
        @Suppress("UNCHECKED_CAST")
        fun getCurrentEvents() = events.getValue(this).copyToList() as List<T>
    }
}

inline fun <reified T : Any> MqttConsumerFactory.createConsumer(topic: String) =
    createConsumer(topic, jacksonTypeRef<T>())
