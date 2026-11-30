package com.noctuai.standalone.service.config

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@ConfigurationProperties(prefix = "application.mqtt.topics.analytics-alarming")
@Validated
data class AnalyticsAlarmingTopics(
    @field:NotBlank val fallDetection: String,
    @field:NotBlank val fireSmoke: String,
    @field:NotBlank val fireSmokeTunnel: String,
    @field:NotBlank val ppe: String,
    @field:NotBlank val flareInspection: String,
    @field:NotBlank val intruderDetection: String
)

@ConfigurationProperties(prefix = "application.mqtt.topics.analytics-reporting")
@Validated
data class ReportingTopics(
    @field:NotBlank val fireSmokeTunnel: String,
    @field:NotBlank val fireSmoke: String,
    @field:NotBlank val ppe: String,
    @field:NotBlank val flareInspection: String,
    @field:NotBlank val intruderDetection: String
)
