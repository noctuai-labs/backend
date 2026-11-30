package com.noctuai.eventprocessor.kafka

import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.eventprocessor.service.TelemetryService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.KafkaHeaders
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Service

@Service
class TelemetryListener(private val telemetryService: TelemetryService) {
    private val logger = KotlinLogging.logger { }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.telemetry}"])
    fun consume(
        @Payload data: KafkaPayload<VPATelemetryDTO>,
        @Header(KafkaHeaders.RECEIVED_KEY) key: String,
        @Header(KafkaHeaders.OFFSET) offset: Long
    ) {
        logger.debug { "Consuming telemetry [ $key ] with offset $offset: [ ${data.message.payload} ]" }
        try {
            telemetryService.processTelemetry(data.message.payload)
        } catch (e: Exception) {
            logger.warn(e) { "Failed to process telemetry, error message: ${e.message}" }
        }
    }
}
