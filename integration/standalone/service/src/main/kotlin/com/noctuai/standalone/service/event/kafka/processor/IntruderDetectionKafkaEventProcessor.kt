package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.event.kafka.extension.toKafkaEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class IntruderDetectionKafkaEventProcessor(
    private val kafkaAlarmingEventSender: KafkaAlarmingEventSender,
    private val streamVpaIdCache: StreamVpaIdCache
) : EventProcessor<IntruderDetectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: IntruderDetectionEventData) {
        logger.info { "Sending Intruder Detection kafka event for eventID ${eventData.id}" }
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(eventData.streamId)
        val intruderDetectionEvent = eventData.toKafkaEventDTO(vpaStreamId = vpaStreamId)
        kafkaAlarmingEventSender.sendAlarmEvent(intruderDetectionEvent)
    }
}
