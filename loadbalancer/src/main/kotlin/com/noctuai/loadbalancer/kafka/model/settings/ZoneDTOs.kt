package com.noctuai.loadbalancer.kafka.model.settings

import com.fasterxml.jackson.annotation.JsonValue

data class ZoneAsNestedPointArraysDTO(
    @get:JsonValue
    val points: List<PointAsArrayDTO>
)

data class ZoneDTO(
    val points: List<PointDTO>
)
