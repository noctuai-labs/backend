package com.noctuai.loadbalancer.service

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.loadbalancer.kafka.model.KafkaStreamStatus
import com.noctuai.loadbalancer.mapper.toStatusInEntity
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

@Service
class StreamStatusService(
    private val streamVpaIdCache: StreamVpaIdCache,
    private val streamStatusCache: StreamStatusCache
) {
    private val logger = KotlinLogging.logger { }

    fun processStatusMessage(message: KafkaStreamStatus) {
        val streamId = streamVpaIdCache.getCorrespondingStreamId(message.vpaStreamId)
        val newStatus = message.status.toStatusInEntity()
        logger.info { "Updating stream status [ $newStatus ] for stream with ID: $streamId with VPA box ID: ${message.appId}" }
        streamStatusCache.updateStatus(streamId, newStatus)
    }
}
