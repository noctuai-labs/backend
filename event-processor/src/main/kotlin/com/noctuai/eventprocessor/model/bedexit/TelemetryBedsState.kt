package com.noctuai.eventprocessor.model.bedexit

data class TelemetryBedsState(
    val occupiedBedsCount: Int,
    val unoccupiedBedsCount: Int
)
