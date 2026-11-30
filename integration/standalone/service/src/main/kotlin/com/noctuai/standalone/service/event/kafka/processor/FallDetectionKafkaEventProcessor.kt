package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.event.kafka.extension.toKafkaEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FallDetectionKafkaEventProcessor(
    private val kafkaAlarmingEventSender: KafkaAlarmingEventSender,
    private val streamVpaIdCache: StreamVpaIdCache
) : EventProcessor<FallDetectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FallDetectionEventData) {
        logger.info { "Sending Fall Detection kafka event for eventID ${eventData.id}" }
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(eventData.streamId)
        val fallDetectionEventData = eventData.toKafkaEventDTO(vpaStreamId = vpaStreamId)
        kafkaAlarmingEventSender.sendAlarmEvent(fallDetectionEventData)
    }
}
