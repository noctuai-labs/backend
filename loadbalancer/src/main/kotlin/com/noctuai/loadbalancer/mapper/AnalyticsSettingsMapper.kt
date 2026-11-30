package com.noctuai.loadbalancer.mapper

import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.loadbalancer.kafka.model.settings.BedExitAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FallDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FireBasedAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionSettingsMonitoringZone
import com.noctuai.loadbalancer.kafka.model.settings.IntruderDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PPEAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PointAsArrayDTO
import com.noctuai.loadbalancer.kafka.model.settings.PointDTO
import com.noctuai.loadbalancer.kafka.model.settings.RoiRectangleDTO
import com.noctuai.loadbalancer.kafka.model.settings.VPAMonitoringZone
import com.noctuai.loadbalancer.kafka.model.settings.ZoneAsNestedPointArraysDTO
import com.noctuai.loadbalancer.kafka.model.settings.ZoneDTO
import com.noctuai.loadbalancer.kafka.model.settings.asAnalyticsSettingsMap
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.model.analytics.FallDetectionAnalytics
import com.noctuai.persistence.model.analytics.FireBasedAnalytics
import com.noctuai.persistence.model.analytics.FlareInspectionAnalytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.MonitoringZone
import com.noctuai.persistence.model.analytics.PPEAnalytics

private val DEFAULT_FLARE_INSPECTION_MONITORING_ZONE_MAP = mapOf(
    "ENTIRE_FRAME_ID" to FlareInspectionSettingsMonitoringZone(
        VPAMonitoringZone(
            topLeft = PointDTO(0.0, 0.0),
            bottomRight = PointDTO(1.0, 1.0)
        )
    )
)

fun Point.toPointAsArrayDTO() = PointAsArrayDTO(x = x, y = y)
fun Point.toDTO() = PointDTO(x = x, y = y)

fun Iterable<Analytics>.toAnalyticsSettingsMap() = associate {
    it.type to it.toAnalyticsSettingsDTO()
}.asAnalyticsSettingsMap()

fun Analytics.toAnalyticsSettingsDTO() = when (this) {
    is BedExitAnalytics -> toBedExitAnalyticsSettingsDTO()
    is FallDetectionAnalytics -> toFallDetectionAnalyticsSettingsDTO()
    is FireBasedAnalytics -> toFireBasedAnalyticsSettingsDTO()
    is FlareInspectionAnalytics -> toFlareInspectionAnalyticsSettingsDTO()
    is PPEAnalytics -> toPPEAnalyticsSettingsDTO()
    is IntruderDetectionAnalytics -> toIntruderDetectionSettingsDTO()
    else -> throw UnsupportedAnalyticsOperationException(this.type)
}

private fun BedExitAnalytics.toBedExitAnalyticsSettingsDTO() = BedExitAnalyticsSettingsDTO(
    personDetectionThreshold = personThreshold,
    headDetectionThreshold = headThreshold,
    bedDetectionThreshold = bedThreshold
)

private fun FallDetectionAnalytics.toFallDetectionAnalyticsSettingsDTO() = FallDetectionAnalyticsSettingsDTO(
    detectionThreshold = detectorThreshold,
    fallThreshold = threshold,
    inclusionZones = inclusionZones.map { it.toNestedArraysDTO() },
    exclusionZones = exclusionZones.map { it.toNestedArraysDTO() }
)

private fun FireBasedAnalytics.toFireBasedAnalyticsSettingsDTO() = FireBasedAnalyticsSettingsDTO(
    fireThreshold = fireThreshold,
    smokeThreshold = smokeThreshold,
    roiRectangle = inclusionZone.points.let { (topLeftPoint, bottomRightPoint) ->
        RoiRectangleDTO(
            topLeft = topLeftPoint.toPointAsArrayDTO(),
            bottomRight = bottomRightPoint.toPointAsArrayDTO()
        )
    }
)

private fun FlareInspectionAnalytics.toFlareInspectionAnalyticsSettingsDTO() = FlareInspectionAnalyticsSettingsDTO(
    fireThreshold = fireThreshold,
    smokeThreshold = smokeThreshold,
    monitoringZones = monitoringZones.toVpaMonitoringZonesMap()
)

private fun PPEAnalytics.toPPEAnalyticsSettingsDTO() = PPEAnalyticsSettingsDTO(
    personDetectionThreshold = personDetectionThreshold,
    vestThreshold = vestThreshold,
    hatThreshold = hatThreshold,
    inclusionZones = inclusionZones.map { it.toNestedArraysDTO() },
    exclusionZones = exclusionZones.map { it.toNestedArraysDTO() }
)

private fun IntruderDetectionAnalytics.toIntruderDetectionSettingsDTO() = IntruderDetectionAnalyticsSettingsDTO(
    intruderDetectionThreshold = intruderDetectionThreshold,
    inclusionZones = inclusionZones.map { it.toDTO() }
)

private fun List<MonitoringZone>.toVpaMonitoringZonesMap(): Map<String, FlareInspectionSettingsMonitoringZone> {
    return if (isEmpty()) {
        DEFAULT_FLARE_INSPECTION_MONITORING_ZONE_MAP
    } else {
        associate {
            it.id.toString() to FlareInspectionSettingsMonitoringZone(
                VPAMonitoringZone(
                    topLeft = it.topLeft.toDTO(),
                    bottomRight = it.bottomRight.toDTO()
                )
            )
        }
    }
}

private fun Zone.toNestedArraysDTO() = ZoneAsNestedPointArraysDTO(points.map { it.toPointAsArrayDTO() })
private fun Zone.toDTO() = ZoneDTO(points.map { it.toDTO() })
