package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.config.ReportingTopics
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class IntruderDetectionReportingMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val reportingTopics: ReportingTopics
) : EventProcessor<IntruderDetectionReportingEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: IntruderDetectionReportingEventData) {
        logger.info { "Sending Intruder Detection Report Mqtt event" }
        val event = eventData.toMqttEventDTO()
        logger.debug { "Event payload [ $event ]" }
        mqttClient.publishUsingDefaultConfig(topic = reportingTopics.intruderDetection, message = event)
    }
}
