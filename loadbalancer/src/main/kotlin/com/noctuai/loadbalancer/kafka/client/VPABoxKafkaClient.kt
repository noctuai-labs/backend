package com.noctuai.loadbalancer.kafka.client

import com.noctuai.commons.kafka.KafkaMessage
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.KafkaPoisonPill
import com.noctuai.loadbalancer.kafka.model.VPALicenseResponse
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID

@Service
class VPABoxKafkaClient(
    private val kafkaTemplate: KafkaTemplate<String, Any>,
    private val topics: KafkaProducerTopics
) {
    private val logger = KotlinLogging.logger { }

    fun sendAnalyticControlRequest(request: AnalyticControlRequest) {
        val payload = createPayload(request)
        logger.info {
            "Sending AnalyticControlRequest, appId: ${request.appId}, requestId: ${request.requestId}"
        }
        kafkaTemplate.send(topics.vpaAnalyticControlRequest, request.appId.toString(), payload)
    }

    fun sendPoisonPill(vpaBoxId: UUID, poisonPill: KafkaPoisonPill) {
        val msg = createPayload(poisonPill)
        logger.info { "Sending message to [ ${topics.vpaPoisonPill} ]: [ $vpaBoxId ], [ $msg ]" }
        kafkaTemplate.send(topics.vpaPoisonPill, vpaBoxId.toString(), msg)
    }

    fun sendLicenseResponse(licenseResponse: VPALicenseResponse) {
        val payload = createPayload(licenseResponse)
        val topic = topics.vpaLicenseResponse
        logger.info { "Sending VPALicenseResponse: $licenseResponse to topic: $topic" }
        kafkaTemplate.send(topic, licenseResponse.appId.toString(), payload)
    }

    private fun <T> createPayload(data: T): KafkaPayload<T> {
        return KafkaPayload(
            KafkaMessage(
                system = "Backend",
                payload = data,
                timestamp = OffsetDateTime.now(),
                uuid = UUID.randomUUID()
            ),
            signature = "test"
        )
    }
}
