package com.noctuai.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "application.security.api")
data class ApiSecurityProperties(val apiKeys: List<ApiKey>)

data class ApiKey(val key: String, val consumer: String)
