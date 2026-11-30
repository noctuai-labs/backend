package com.noctuai.eventprocessor.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.bed-exit.detection.thresholds")
class BedExitAlgorithmThresholds(
    val bodyInBedFactor: BodyInBedFactor
)

data class BodyInBedFactor(
    val standard: Float,
    val bottomCenterInBed: Float
)
