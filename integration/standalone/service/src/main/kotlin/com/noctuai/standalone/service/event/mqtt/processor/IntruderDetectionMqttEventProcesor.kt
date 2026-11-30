package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class IntruderDetectionMqttEventProcesor(
    private val alarmingTopics: AnalyticsAlarmingTopics,
    private val mqttClient: PreConfiguredMqttClient,
    private val streamSimpleDataService: StreamSimpleDataService
) : EventProcessor<IntruderDetectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: IntruderDetectionEventData) {
        val streamName = streamSimpleDataService.getStreamName(eventData.streamId)
        val event = eventData.toMqttEventDTO(streamName)
        val topic = alarmingTopics.intruderDetection
        logger.info { "Sending Intruder Detection item event to topic $topic, eventData ID ${eventData.id}, streamId: ${eventData.streamId}" }
        logger.debug { "Event: ${eventData.id} content: [$event]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = event)
    }
}
