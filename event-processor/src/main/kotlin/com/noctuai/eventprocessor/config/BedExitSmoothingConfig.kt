package com.noctuai.eventprocessor.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.bed-exit.smoothing")
data class BedExitSmoothingConfig(
    val threshold: Double,
    val windowSize: Int
)
