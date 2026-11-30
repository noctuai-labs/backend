package com.noctuai.loadbalancer.kafka.model.settings

import java.math.BigDecimal

data class FallDetectionAnalyticsSettingsDTO(
    val detectionThreshold: BigDecimal,
    val fallThreshold: BigDecimal,
    val inclusionZones: List<ZoneAsNestedPointArraysDTO>,
    val exclusionZones: List<ZoneAsNestedPointArraysDTO>
) : AnalyticsSettingsDTO
