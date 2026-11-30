package com.noctuai.loadbalancer.config

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@ConfigurationProperties("application.kafka.topics.outbound")
@Validated
data class KafkaProducerTopics(
    @field:NotBlank val vpaPoisonPill: String,
    @field:NotBlank val vpaLicenseResponse: String,
    @field:NotBlank val vpaAnalyticControlRequest: String,
    @field:NotBlank val alarmingEvent: String,
    @field:NotBlank val alarmEnded: String
)
