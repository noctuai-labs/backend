package com.noctuai.standalone.service.event.mqtt.processor

import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FireSmokeMqttEventProcessor(
    private val streamSimpleDataService: StreamSimpleDataService,
    private val mqttClient: PreConfiguredMqttClient,
    private val analyticsAlarmingTopics: AnalyticsAlarmingTopics
) : EventProcessor<FireSmokeEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FireSmokeEventData) {
        val topic = when (eventData.telemetry.analyticsType) {
            FireSmokeAnalyticsType.FIRE_SMOKE -> analyticsAlarmingTopics.fireSmoke
            FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL -> analyticsAlarmingTopics.fireSmokeTunnel
        }
        val streamName = streamSimpleDataService.getStreamName(eventData.streamId)
        logger.info { "Sending Mqtt message to topic [ $topic ] for event [ ${eventData.id} ]" }
        mqttClient.publishUsingDefaultConfig(topic = topic, message = eventData.toMqttEventDTO(streamName))
    }
}
