package com.noctuai.loadbalancer.kafka.model.settings

import java.math.BigDecimal

data class BedExitAnalyticsSettingsDTO(
    val personDetectionThreshold: BigDecimal,
    val headDetectionThreshold: BigDecimal,
    val bedDetectionThreshold: BigDecimal
) : AnalyticsSettingsDTO
