package com.noctuai.standalone.service.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.ffprobe")
class FFProbeConfiguration(
    val timeoutMicroseconds: Long,
    val retryDelayMin: Long,
    val retryDelayMax: Long,
    val retryableErrors: List<RetryableError>
)

data class RetryableError(val errorCode: String, val numberOfRetries: Int)
