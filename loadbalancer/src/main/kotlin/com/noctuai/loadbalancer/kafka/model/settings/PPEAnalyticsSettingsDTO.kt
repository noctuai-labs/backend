package com.noctuai.loadbalancer.kafka.model.settings

import java.math.BigDecimal

data class PPEAnalyticsSettingsDTO(
    val personDetectionThreshold: BigDecimal,
    val vestThreshold: BigDecimal,
    val hatThreshold: BigDecimal,
    val inclusionZones: List<ZoneAsNestedPointArraysDTO>,
    val exclusionZones: List<ZoneAsNestedPointArraysDTO>
) : AnalyticsSettingsDTO
