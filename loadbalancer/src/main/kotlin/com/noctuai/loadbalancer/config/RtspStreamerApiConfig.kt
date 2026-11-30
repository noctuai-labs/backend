package com.noctuai.loadbalancer.config

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@ConfigurationProperties("application.rtsp-streamer.api")
@Validated
class RtspStreamerApiConfig(
    @field:NotBlank val rtspUrl: String,
    @field:NotBlank val apiUrl: String
)
