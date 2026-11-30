package com.noctuai.loadbalancer.kafka.model.settings

import java.math.BigDecimal

data class IntruderDetectionAnalyticsSettingsDTO(
    val intruderDetectionThreshold: BigDecimal,
    val inclusionZones: List<ZoneDTO>
) : AnalyticsSettingsDTO
