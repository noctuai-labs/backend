package com.noctuai.loadbalancer.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.heartbeat")
data class HeartbeatConfig(
    val maxPingTimeoutMs: Long
)
