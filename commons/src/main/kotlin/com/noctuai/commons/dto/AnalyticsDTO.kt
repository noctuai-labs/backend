package com.noctuai.commons.dto

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.MonitoringZoneDTO
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import java.math.BigDecimal

sealed interface AnalyticsDTO {
    val type: AnalyticsType
}

data class FallDetectionAnalyticsDTO(
    val threshold: BigDecimal,
    val detectorThreshold: BigDecimal,
    val inclusionZones: List<Zone>,
    val exclusionZones: List<Zone>
) : AnalyticsDTO {
    override val type = AnalyticsType.FallDetection
}

data class BedExitAnalyticsDTO(
    val personThreshold: BigDecimal,
    val headThreshold: BigDecimal,
    val bedThreshold: BigDecimal,
    val minBedExitSeconds: Int,
    val minBedEnterSeconds: Int
) : AnalyticsDTO {
    override val type = AnalyticsType.BedExit
}

data class PPEAnalyticsDTO(
    val detectorThreshold: BigDecimal,
    val vestThreshold: BigDecimal,
    val hardHatThreshold: BigDecimal,
    val inclusionZones: List<Zone>,
    val exclusionZones: List<Zone>,
    val trackedItems: PPETrackedItemsDTO
) : AnalyticsDTO {
    override val type = AnalyticsType.PPE
}

data class FireBasedAnalyticsDTO(
    override val type: AnalyticsType,
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal,
    val roi: List<Point>
) : AnalyticsDTO

data class FlareInspectionAnalyticsDTO(
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal,
    val monitoringZones: List<MonitoringZoneDTO>
) : AnalyticsDTO {
    override val type = AnalyticsType.FlareInspection
}

data class IntruderDetectionAnalyticsDTO(
    val intruderDetectionThreshold: BigDecimal,
    val inclusionZones: List<Zone>
) : AnalyticsDTO {
    override val type = AnalyticsType.IntruderDetection
}
