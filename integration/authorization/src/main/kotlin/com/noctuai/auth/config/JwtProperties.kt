package com.noctuai.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.security.jwt")
data class JwtProperties(
    val secret: String,
    val expirationTimeMinutes: Int
)
