package com.noctuai.commons.types

import com.noctuai.commons.validation.zone.PointsValueValid
import com.noctuai.commons.validation.zone.roi.RoiPointsCountValid
import java.util.UUID

data class Zone(
    @field:PointsValueValid
    val points: List<Point>
)

data class MonitoringZoneDTO(
    val id: UUID?,
    @field:PointsValueValid
    @field:RoiPointsCountValid
    val zoneRectangle: List<Point>
)
