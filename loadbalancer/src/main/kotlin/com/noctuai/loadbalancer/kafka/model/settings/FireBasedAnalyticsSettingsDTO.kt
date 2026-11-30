package com.noctuai.loadbalancer.kafka.model.settings

import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

data class FireBasedAnalyticsSettingsDTO(
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal,
    @JsonProperty("roiRect") val roiRectangle: RoiRectangleDTO
) : AnalyticsSettingsDTO

data class RoiRectangleDTO(
    val topLeft: PointAsArrayDTO,
    val bottomRight: PointAsArrayDTO
)
