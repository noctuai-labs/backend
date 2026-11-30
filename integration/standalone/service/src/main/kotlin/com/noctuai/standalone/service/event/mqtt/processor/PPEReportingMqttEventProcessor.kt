package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.ppe.PPEReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.config.ReportingTopics
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class PPEReportingMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val reportingTopics: ReportingTopics
) : EventProcessor<PPEReportingEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: PPEReportingEventData) {
        val topic = reportingTopics.ppe
        logger.info { "Sending Mqtt message to topic [ $topic ] for reporting event" }
        logger.debug { "Event payload [ $eventData ]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = eventData)
    }
}
