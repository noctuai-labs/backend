package com.noctuai.integrationtest.starter

import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.hivemq.HiveMQContainer
import org.testcontainers.utility.DockerImageName

private const val HIVE_MQ_VERSION = "2023.5"

interface HiveMQStarter {
    companion object {
        private val hiveMqContainer = HiveMQContainer(DockerImageName.parse("hivemq/hivemq-ce:$HIVE_MQ_VERSION"))
            .apply { start() }

        @DynamicPropertySource
        @JvmStatic
        fun mqttProperties(registry: DynamicPropertyRegistry) {
            registry.add("application.mqtt.server") { "tcp://${hiveMqContainer.host}:${hiveMqContainer.mqttPort}" }
        }
    }
}
