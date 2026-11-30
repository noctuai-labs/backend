package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FallDetectionMqttEventProcessor(
    private val mqttClient: PreConfiguredMqttClient,
    private val alarmingTopics: AnalyticsAlarmingTopics,
    private val streamSimpleDataService: StreamSimpleDataService
) : EventProcessor<FallDetectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FallDetectionEventData) {
        val streamName = streamSimpleDataService.getStreamName(eventData.streamId)
        val event = eventData.toMqttEventDTO(streamName)
        val topic = alarmingTopics.fallDetection
        logger.info { "Sending FallDetection alarm event to topic $topic with content $event" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = event)
    }
}
