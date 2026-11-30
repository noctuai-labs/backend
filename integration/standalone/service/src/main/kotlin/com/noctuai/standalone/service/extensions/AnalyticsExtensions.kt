package com.noctuai.standalone.service.extensions

import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.dto.BedExitAnalyticsDTO
import com.noctuai.commons.dto.BedExitAnalyticsUpdateDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.FireBasedAnalyticsDTO
import com.noctuai.commons.dto.FireBasedAnalyticsUpdateDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.IntruderDetectionAnalyticsDTO
import com.noctuai.commons.dto.IntruderDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.PPEAnalyticsDTO
import com.noctuai.commons.dto.PPEAnalyticsUpdateDTO
import com.noctuai.commons.dto.PPETrackedItemsDTO
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.commons.types.MonitoringZoneDTO
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.model.analytics.FallDetectionAnalytics
import com.noctuai.persistence.model.analytics.FireBasedAnalytics
import com.noctuai.persistence.model.analytics.FlareInspectionAnalytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.MonitoringZone
import com.noctuai.persistence.model.analytics.PPEAnalytics
import java.util.UUID

fun Analytics.toDTO(): AnalyticsDTO = when (this) {
    is FallDetectionAnalytics -> FallDetectionAnalyticsDTO(
        threshold = threshold,
        detectorThreshold = detectorThreshold,
        inclusionZones = inclusionZones,
        exclusionZones = exclusionZones
    )

    is BedExitAnalytics -> BedExitAnalyticsDTO(
        personThreshold = personThreshold,
        headThreshold = headThreshold,
        bedThreshold = bedThreshold,
        minBedExitSeconds = minBedExitSeconds,
        minBedEnterSeconds = minBedEnterSeconds
    )

    is PPEAnalytics -> PPEAnalyticsDTO(
        detectorThreshold = personDetectionThreshold,
        vestThreshold = vestThreshold,
        hardHatThreshold = hatThreshold,
        inclusionZones = inclusionZones,
        exclusionZones = exclusionZones,
        trackedItems = trackedItems.toTrackedItemsDTO()
    )

    is FireBasedAnalytics -> FireBasedAnalyticsDTO(
        type = type,
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        roi = inclusionZone.points
    )

    is FlareInspectionAnalytics -> FlareInspectionAnalyticsDTO(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        monitoringZones = monitoringZones.map { it.toDTO() }
    )

    is IntruderDetectionAnalytics -> IntruderDetectionAnalyticsDTO(
        intruderDetectionThreshold = intruderDetectionThreshold,
        inclusionZones = inclusionZones
    )

    else -> throw UnsupportedAnalyticsOperationException(type, "Unsupported analytics type: $type")
}

fun <T : Analytics> T.updateByDTO(analyticsUpdateDTO: AnalyticsUpdateDTO): T = apply {
    when (this) {
        is FallDetectionAnalytics -> {
            val typedDTO = analyticsUpdateDTO as FallDetectionAnalyticsUpdateDTO
            this.detectorThreshold = typedDTO.detectorThreshold
            this.threshold = typedDTO.threshold
            this.inclusionZones = typedDTO.inclusionZones
            this.exclusionZones = typedDTO.exclusionZones
        }

        is BedExitAnalytics -> {
            val typedDTO = analyticsUpdateDTO as BedExitAnalyticsUpdateDTO
            this.personThreshold = typedDTO.personThreshold
            this.headThreshold = typedDTO.headThreshold
            this.bedThreshold = typedDTO.bedThreshold
            this.minBedExitSeconds = typedDTO.minBedExitSeconds
            this.minBedEnterSeconds = typedDTO.minBedEnterSeconds
        }

        is PPEAnalytics -> {
            val typedDTO = analyticsUpdateDTO as PPEAnalyticsUpdateDTO
            this.personDetectionThreshold = typedDTO.detectorThreshold
            this.vestThreshold = typedDTO.vestThreshold
            this.hatThreshold = typedDTO.hardHatThreshold
            this.inclusionZones = typedDTO.inclusionZones
            this.exclusionZones = typedDTO.exclusionZones
            this.trackedItems = typedDTO.trackedItems.toTrackedItemsSet()
        }

        is FireBasedAnalytics -> {
            val typedDTO = analyticsUpdateDTO as FireBasedAnalyticsUpdateDTO
            this.fireThreshold = typedDTO.fireThreshold
            this.smokeThreshold = typedDTO.smokeThreshold
            this.inclusionZone = typedDTO.roi.toZone()
        }

        is FlareInspectionAnalytics -> {
            val typedDTO = analyticsUpdateDTO as FlareInspectionAnalyticsUpdateDTO
            this.fireThreshold = typedDTO.fireThreshold
            this.smokeThreshold = typedDTO.smokeThreshold
            this.monitoringZones = typedDTO.monitoringZones.map { it.toModelInEntity() }
        }

        is IntruderDetectionAnalytics -> {
            val typedDTO = analyticsUpdateDTO as IntruderDetectionAnalyticsUpdateDTO
            this.inclusionZones = typedDTO.inclusionZones
            this.intruderDetectionThreshold = typedDTO.intruderDetectionThreshold
        }
    }
}

private fun PPETrackedItemsDTO.toTrackedItemsSet(): Set<PPETrackedItem> = buildSet {
    if (isVestTracked) add(PPETrackedItem.VEST)
    if (isHardHatTracked) add(PPETrackedItem.HARD_HAT)
}

private fun MonitoringZoneDTO.toModelInEntity() = MonitoringZone(
    id = id ?: UUID.randomUUID(),
    topLeft = zoneRectangle.first(),
    bottomRight = zoneRectangle.last()
)

private fun MonitoringZone.toDTO() = MonitoringZoneDTO(
    id = id,
    zoneRectangle = listOf(topLeft, bottomRight)
)

private fun Set<PPETrackedItem>.toTrackedItemsDTO(): PPETrackedItemsDTO = PPETrackedItemsDTO(
    isVestTracked = PPETrackedItem.VEST in this,
    isHardHatTracked = PPETrackedItem.HARD_HAT in this
)

private fun List<Point>.toZone() = Zone(this)
