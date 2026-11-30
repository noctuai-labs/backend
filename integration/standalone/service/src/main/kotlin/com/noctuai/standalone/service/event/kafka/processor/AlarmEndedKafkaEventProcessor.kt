package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.event.kafka.extension.toKafkaEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class AlarmEndedKafkaEventProcessor(
    private val kafkaAlarmingEventSender: KafkaAlarmingEventSender
) : EventProcessor<AlarmingEventData.Ended> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: AlarmingEventData.Ended) {
        logger.info { "Processing Alarm Ended event data: $eventData" }
        kafkaAlarmingEventSender.sendAlarmEndedEvent(eventData.toKafkaEventDTO())
    }
}
