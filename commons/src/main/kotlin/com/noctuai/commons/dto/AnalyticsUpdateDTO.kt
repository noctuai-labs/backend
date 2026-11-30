package com.noctuai.commons.dto

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.MonitoringZoneDTO
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.commons.validation.zone.PointsValueValid
import com.noctuai.commons.validation.zone.ZoneIntersectionValid
import com.noctuai.commons.validation.zone.ZonePointsCountValid
import com.noctuai.commons.validation.zone.ZonesNumberValid
import com.noctuai.commons.validation.zone.roi.AspectRatioValid
import com.noctuai.commons.validation.zone.roi.RoiPointsCountValid
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import java.math.BigDecimal

sealed interface AnalyticsUpdateDTO {
    val type: AnalyticsType
}

data class FallDetectionAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val threshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val detectorThreshold: BigDecimal,

    @field:Valid
    @field:ZonesNumberValid(maxZonesCount = 10)
    @field:ZoneIntersectionValid
    @field:ZonePointsCountValid(zoneMinimumPointCount = 3, zoneMaximumPointCount = 14)
    val inclusionZones: List<Zone>,

    @field:Valid
    @field:ZonesNumberValid(maxZonesCount = 10)
    @field:ZoneIntersectionValid
    @field:ZonePointsCountValid(zoneMinimumPointCount = 3, zoneMaximumPointCount = 14)
    val exclusionZones: List<Zone>
) : AnalyticsUpdateDTO {
    override val type = AnalyticsType.FallDetection
}

data class BedExitAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val personThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val headThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val bedThreshold: BigDecimal,

    val minBedExitSeconds: Int,
    val minBedEnterSeconds: Int
) : AnalyticsUpdateDTO {
    override val type = AnalyticsType.BedExit
}

data class PPEAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val detectorThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val vestThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val hardHatThreshold: BigDecimal,

    @field:Valid
    @field:ZonesNumberValid(maxZonesCount = 10)
    @field:ZoneIntersectionValid
    @field:ZonePointsCountValid(zoneMinimumPointCount = 3, zoneMaximumPointCount = 14)
    val inclusionZones: List<Zone>,

    @field:Valid
    @field:ZonesNumberValid(maxZonesCount = 10)
    @field:ZoneIntersectionValid
    @field:ZonePointsCountValid(zoneMinimumPointCount = 3, zoneMaximumPointCount = 14)
    val exclusionZones: List<Zone>,

    val trackedItems: PPETrackedItemsDTO
) : AnalyticsUpdateDTO {
    override val type = AnalyticsType.PPE
}

data class FireBasedAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val fireThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val smokeThreshold: BigDecimal,

    @field:AspectRatioValid
    @field:PointsValueValid
    @field:RoiPointsCountValid
    val roi: List<Point>,

    override val type: AnalyticsType
) : AnalyticsUpdateDTO

data class FlareInspectionAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val fireThreshold: BigDecimal,

    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val smokeThreshold: BigDecimal,

    val monitoringZones: List<MonitoringZoneDTO>
) : AnalyticsUpdateDTO {
    override val type = AnalyticsType.FlareInspection
}

data class IntruderDetectionAnalyticsUpdateDTO(
    @field:DecimalMin("0.1", message = "Value should be greater or equal 0.1")
    @field:DecimalMax("1.0", message = "Value should be smaller or equal 1.0")
    val intruderDetectionThreshold: BigDecimal,

    @field:Valid
    @field:ZonesNumberValid(maxZonesCount = 10)
    @field:ZoneIntersectionValid
    @field:ZonePointsCountValid(zoneMinimumPointCount = 3, zoneMaximumPointCount = 14)
    val inclusionZones: List<Zone>
) : AnalyticsUpdateDTO {
    override val type = AnalyticsType.IntruderDetection
}
