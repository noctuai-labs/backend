package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.standalone.service.event.kafka.model.KafkaAlarmEndedDTO
import com.noctuai.standalone.service.event.kafka.model.KafkaAlarmingEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service

@Service
class KafkaAlarmingEventSender(
    private val kafkaProducerTopics: KafkaProducerTopics,
    private val kafkaTemplate: KafkaTemplate<String, Any>
) {
    private val logger = KotlinLogging.logger { }

    fun sendAlarmEvent(event: KafkaAlarmingEventDTO) {
        logger.info { "Sending kafka alarming event for stream ${event.streamId} and analytics ${event.analyticsType}" }
        kafkaTemplate.send(kafkaProducerTopics.alarmingEvent, event.streamId, event)
    }

    fun sendAlarmEndedEvent(event: KafkaAlarmEndedDTO) {
        logger.info { "Sending kafka alarm ended event: $event" }
        kafkaTemplate.send(kafkaProducerTopics.alarmEnded, event.alarmId, event)
    }
}
