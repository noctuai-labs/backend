package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.config.ReportingTopics
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FlareInspectionReportingMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val reportingTopics: ReportingTopics
) : EventProcessor<FlareInspectionReportingEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FlareInspectionReportingEventData) {
        val topic = reportingTopics.flareInspection
        val event = eventData.toMqttEventDTO()
        logger.info { "Sending Mqtt message to topic [ $topic ] for flare inspection reporting event with ID: ${eventData.id}" }
        logger.debug { "Event with ID: ${eventData.id} payload [ $event ]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = event)
    }
}
