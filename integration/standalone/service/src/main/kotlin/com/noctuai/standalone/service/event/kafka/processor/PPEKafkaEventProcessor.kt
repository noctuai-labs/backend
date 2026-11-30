package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.event.kafka.extension.toKafkaEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class PPEKafkaEventProcessor(
    private val streamVpaIdCache: StreamVpaIdCache,
    private val kafkaAlarmingEventSender: KafkaAlarmingEventSender
) : EventProcessor<PPEEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: PPEEventData) {
        logger.info { "Sending PPE missing item kafka event for eventID ${eventData.id}" }
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(eventData.streamId)
        val ppeEventData = eventData.toKafkaEventDTO(vpaStreamId = vpaStreamId)
        kafkaAlarmingEventSender.sendAlarmEvent(ppeEventData)
    }
}
