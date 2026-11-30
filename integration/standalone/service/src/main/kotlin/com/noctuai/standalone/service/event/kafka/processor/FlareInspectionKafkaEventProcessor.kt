package com.noctuai.standalone.service.event.kafka.processor

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.standalone.service.event.kafka.extension.toKafkaEventDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class FlareInspectionKafkaEventProcessor(
    private val streamVpaIdCache: StreamVpaIdCache,
    private val kafkaAlarmingEventSender: KafkaAlarmingEventSender
) : EventProcessor<FlareInspectionEventData> {
    private val logger = KotlinLogging.logger { }

    override fun processEvent(eventData: FlareInspectionEventData) {
        logger.info { "Sending ${eventData.eventType} kafka event for eventID ${eventData.id}" }
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(eventData.streamId)
        val flareInspectionEventData = eventData.toKafkaEventDTO(vpaStreamId = vpaStreamId)
        kafkaAlarmingEventSender.sendAlarmEvent(flareInspectionEventData)
    }
}
