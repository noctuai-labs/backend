package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FlareInspectionMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val analyticsAlarmingTopics: AnalyticsAlarmingTopics
) : EventProcessor<FlareInspectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FlareInspectionEventData) {
        val topic = analyticsAlarmingTopics.flareInspection
        logger.info {
            "Sending FlareInspection  event to topic $topic, zone ID  ${eventData.zoneId}," +
                " eventData ID ${eventData.id}, streamId: ${eventData.streamId}"
        }
        logger.debug { "Event: ${eventData.id} content: [$eventData]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = eventData)
    }
}
