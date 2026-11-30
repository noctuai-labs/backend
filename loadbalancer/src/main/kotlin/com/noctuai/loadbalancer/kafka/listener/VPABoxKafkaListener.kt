package com.noctuai.loadbalancer.kafka.listener

import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.loadbalancer.config.AnalyticControlTaskMap
import com.noctuai.loadbalancer.kafka.model.KafkaHeartbeat
import com.noctuai.loadbalancer.kafka.model.KafkaStreamStatus
import com.noctuai.loadbalancer.kafka.model.KafkaVPABoxStart
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponse
import com.noctuai.loadbalancer.service.HeartbeatService
import com.noctuai.loadbalancer.service.StreamStatusService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.KafkaHeaders
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class VPABoxKafkaListener(
    private val heartbeatService: HeartbeatService,
    private val streamStatusService: StreamStatusService,
    private val analyticControlTaskMap: AnalyticControlTaskMap
) {
    private val logger = KotlinLogging.logger { }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.vpa-heartbeat}"])
    fun consumeHeartbeat(
        @Payload payload: KafkaPayload<KafkaHeartbeat>,
        @Header(KafkaHeaders.RECEIVED_KEY) key: String
    ) {
        logger.debug { "Got message with key: $key and message: ${payload.message.payload}" }
        val vpaBoxId = UUID.fromString(key)
        heartbeatService.processHeartbeatMessage(vpaBoxId)
    }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.vpa-start}"])
    fun consumeStart(
        @Payload payload: KafkaPayload<KafkaVPABoxStart>,
        @Header(KafkaHeaders.RECEIVED_KEY) key: String
    ) {
        val message = payload.message.payload
        logger.debug { "Got message with key: [ $key ] and message: [ $message ]" }
        heartbeatService.processStartMessage(message)
    }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.vpa-stream-status}"])
    fun consumeStreamStatus(
        @Payload payload: KafkaPayload<KafkaStreamStatus>,
        @Header(KafkaHeaders.RECEIVED_KEY) key: String
    ) {
        val message = payload.message.payload
        logger.debug { "Got message with key: [ $key ] and message: [ $message ]" }
        try {
            streamStatusService.processStatusMessage(message)
        } catch (streamNotFound: StreamNotFoundException) {
            logger.warn { "Trying to update stream status [ ${message.status} ] on non existing stream [ ${message.vpaStreamId} ]" }
        }
    }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.vpa-analytic-control-response}"])
    fun consumeAnalyticControlResponse(
        @Payload payload: KafkaPayload<AnalyticControlResponse>,
        @Header(KafkaHeaders.RECEIVED_KEY) key: String
    ) {
        val response = payload.message.payload
        logger.info { "Received AnalyticControlResponse for requestId: ${response.requestId}, appID: ${response.appId}" }
        analyticControlTaskMap.completeTask(response.requestId, response)
    }
}
