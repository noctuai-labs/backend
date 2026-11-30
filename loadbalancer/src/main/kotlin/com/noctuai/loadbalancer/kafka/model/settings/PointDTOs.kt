package com.noctuai.loadbalancer.kafka.model.settings

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonPropertyOrder

data class PointDTO(
    val x: Double,
    val y: Double
)

@JsonFormat(shape = JsonFormat.Shape.ARRAY)
@JsonPropertyOrder("x", "y")
data class PointAsArrayDTO(
    val x: Double,
    val y: Double
) : AnalyticsSettingsDTO
