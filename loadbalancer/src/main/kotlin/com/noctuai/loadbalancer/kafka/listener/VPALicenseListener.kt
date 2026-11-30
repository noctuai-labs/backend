package com.noctuai.loadbalancer.kafka.listener

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.loadbalancer.kafka.client.VPABoxKafkaClient
import com.noctuai.loadbalancer.kafka.model.VPALicenseRequest
import com.noctuai.loadbalancer.kafka.model.VPALicenseResponse
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Service

@Service
class VPALicenseListener(
    private val vpaBoxKafkaClient: VPABoxKafkaClient,
    private val availableAnalyticsService: AvailableAnalyticsService
) {
    private val logger = KotlinLogging.logger { }

    @KafkaListener(topics = ["\${application.kafka.topics.inbound.vpa-license-request}"])
    fun consumeLicenseRequest(@Payload payload: KafkaPayload<VPALicenseRequest>) {
        val vpaLicenseRequest = payload.message.payload
        logger.info { "Received VPALicenseRequest: $vpaLicenseRequest" }
        vpaBoxKafkaClient.sendLicenseResponse(
            VPALicenseResponse(
                appId = vpaLicenseRequest.appId,
                requestId = vpaLicenseRequest.requestId,
                enabledAnalytics = availableAnalyticsService.getRegisteredAnalyticsTypes().toList()
            )
        )
    }
}
