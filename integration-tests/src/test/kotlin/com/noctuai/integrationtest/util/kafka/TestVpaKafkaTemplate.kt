package com.noctuai.integrationtest.util.kafka

import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.integrationtest.collection.toTestKafkaPayload
import com.noctuai.loadbalancer.kafka.model.KafkaStreamStatus
import com.noctuai.loadbalancer.kafka.model.VPALicenseRequest
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

@Component
class TestVpaKafkaTemplate(
    private val kafkaTemplate: KafkaTemplate<String, Any>,
    @Value("\${application.kafka.topics.inbound.telemetry}") private val telemetryTopic: String,
    @Value("\${application.kafka.topics.inbound.vpa-license-request}") private val licenseRequestTopic: String,
    @Value("\${application.kafka.topics.inbound.vpa-stream-status}") private val streamStatusTopic: String
) {
    private val logger = KotlinLogging.logger { }

    fun sendTelemetryEvent(telemetry: VPATelemetryDTO) {
        logger.info { "Sending mocked telemetry event for vpaStreamId: ${telemetry.vpaStreamId} and timestamp: ${telemetry.timestamp}" }
        kafkaTemplate.send(telemetryTopic, telemetry.vpaStreamId, telemetry.toTestKafkaPayload()).get()
    }

    fun sendLicenseRequestEvent(licenseRequest: VPALicenseRequest) {
        logger.info { "Sending mocked license request event: $licenseRequest" }
        kafkaTemplate.send(
            licenseRequestTopic,
            licenseRequest.appId.toString(),
            licenseRequest.toTestKafkaPayload()
        ).get()
    }

    fun sendStreamStatusEvent(kafkaStreamStatus: KafkaStreamStatus) {
        logger.info { "Sending mocked kafka stream status event: $kafkaStreamStatus" }
        kafkaTemplate.send(
            streamStatusTopic,
            kafkaStreamStatus.vpaStreamId,
            kafkaStreamStatus.toTestKafkaPayload()
        )
    }
}
