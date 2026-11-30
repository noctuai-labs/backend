package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.commons.enums.EventType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.config.ReportingTopics
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FireSmokeReportingMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val reportingTopics: ReportingTopics
) : EventProcessor<FireSmokeReportingEventData> {
    private val logger = KotlinLogging.logger { }
    private val fireSmokeEventTypes = enumSetOf(EventType.FIRE, EventType.SMOKE)

    override fun processEvent(eventData: FireSmokeReportingEventData) {
        val topic = when (eventData.eventType) {
            in fireSmokeEventTypes -> reportingTopics.fireSmoke
            else -> reportingTopics.fireSmokeTunnel
        }
        logger.info { "Sending Mqtt message to topic [ $topic ] for reporting event" }
        logger.debug { "Event payload [ $eventData ]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = eventData)
    }
}
