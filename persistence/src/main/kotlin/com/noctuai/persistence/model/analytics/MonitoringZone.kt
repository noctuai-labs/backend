package com.noctuai.persistence.model.analytics

import com.noctuai.commons.types.Point
import java.util.UUID

data class MonitoringZone(
    val id: UUID = UUID.randomUUID(),
    val topLeft: Point,
    val bottomRight: Point
)
