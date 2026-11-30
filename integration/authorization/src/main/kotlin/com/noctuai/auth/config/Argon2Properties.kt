package com.noctuai.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.security.argon2")
data class Argon2Properties(
    val saltLength: Int,
    val hashLength: Int,
    val parallelism: Int,
    val memory: Int,
    val iterations: Int
)
