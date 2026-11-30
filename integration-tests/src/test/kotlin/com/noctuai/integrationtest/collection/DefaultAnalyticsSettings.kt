package com.noctuai.integrationtest.collection

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.loadbalancer.kafka.model.settings.BedExitAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FallDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FireBasedAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionSettingsMonitoringZone
import com.noctuai.loadbalancer.kafka.model.settings.IntruderDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PPEAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PointDTO
import com.noctuai.loadbalancer.kafka.model.settings.RoiRectangleDTO
import com.noctuai.loadbalancer.kafka.model.settings.VPAMonitoringZone
import com.noctuai.loadbalancer.mapper.toPointAsArrayDTO
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.model.analytics.FallDetectionAnalytics
import com.noctuai.persistence.model.analytics.FireBasedAnalytics
import com.noctuai.persistence.model.analytics.FlareInspectionAnalytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.PPEAnalytics

fun createDefaultFireBasedAnalyticsSettingsDTO() = FireBasedAnalyticsSettingsDTO(
    fireThreshold = FireBasedAnalytics.DEFAULT_FIRE_THRESHOLD,
    smokeThreshold = FireBasedAnalytics.DEFAULT_SMOKE_THRESHOLD,
    roiRectangle = FireBasedAnalytics.DEFAULT_INCLUSION_ZONE.points.let { (topLeftPoint, bottomRightPoint) ->
        RoiRectangleDTO(
            topLeft = topLeftPoint.toPointAsArrayDTO(),
            bottomRight = bottomRightPoint.toPointAsArrayDTO()
        )
    }
)

fun createDefaultFallDetectionAnalyticsSettingsDTO() = FallDetectionAnalyticsSettingsDTO(
    fallThreshold = FallDetectionAnalytics.DEFAULT_THRESHOLD,
    detectionThreshold = FallDetectionAnalytics.DEFAULT_DETECTOR_THRESHOLD,
    inclusionZones = FallDetectionAnalytics.DEFAULT_INCLUSION_ZONES.toNestedArraysVpaZoneSettings(),
    exclusionZones = emptyList()
)

fun createDefaultPPEAnalyticsSettingsDTO() = PPEAnalyticsSettingsDTO(
    personDetectionThreshold = PPEAnalytics.DEFAULT_PERSON_DETECTION_THRESHOLD,
    vestThreshold = PPEAnalytics.DEFAULT_VEST_THRESHOLD,
    hatThreshold = PPEAnalytics.DEFAULT_HAT_THRESHOLD,
    inclusionZones = PPEAnalytics.DEFAULT_INCLUSION_ZONES.toNestedArraysVpaZoneSettings(),
    exclusionZones = emptyList()
)

fun createDefaultBedExitAnalyticsSettingsDTO() = BedExitAnalyticsSettingsDTO(
    personDetectionThreshold = BedExitAnalytics.DEFAULT_PERSON_THRESHOLD,
    headDetectionThreshold = BedExitAnalytics.DEFAULT_HEAD_THRESHOLD,
    bedDetectionThreshold = BedExitAnalytics.DEFAULT_BED_THRESHOLD
)

fun createDefaultFlareInspectionAnalyticsSettingsDTO() = FlareInspectionAnalyticsSettingsDTO(
    fireThreshold = FlareInspectionAnalytics.DEFAULT_FIRE_THRESHOLD,
    smokeThreshold = FlareInspectionAnalytics.DEFAULT_SMOKE_THRESHOLD,
    monitoringZones = mapOf(
        "ENTIRE_FRAME_ID" to FlareInspectionSettingsMonitoringZone(
            roiRectangle = VPAMonitoringZone(
                topLeft = PointDTO(x = 0.0, y = 0.0),
                bottomRight = PointDTO(x = 1.0, y = 1.0)
            )
        )
    )
)

fun createDefaultIntruderDetectionAnalyticsSettingsDTO() = IntruderDetectionAnalyticsSettingsDTO(
    intruderDetectionThreshold = IntruderDetectionAnalytics.DEFAULT_INTRUDER_DETECTION_THRESHOLD,
    inclusionZones = IntruderDetectionAnalytics.DEFAULT_INCLUSION_ZONES.toVpaZoneSettings()
)

fun createDefaultAnalyticsSettings(analyticsType: AnalyticsType) = when (analyticsType) {
    AnalyticsType.FallDetection -> createDefaultFallDetectionAnalyticsSettingsDTO()
    AnalyticsType.BedExit -> createDefaultBedExitAnalyticsSettingsDTO()
    AnalyticsType.PPE -> createDefaultPPEAnalyticsSettingsDTO()
    AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel -> createDefaultFireBasedAnalyticsSettingsDTO()
    AnalyticsType.FlareInspection -> createDefaultFlareInspectionAnalyticsSettingsDTO()
    AnalyticsType.IntruderDetection -> createDefaultIntruderDetectionAnalyticsSettingsDTO()
}
