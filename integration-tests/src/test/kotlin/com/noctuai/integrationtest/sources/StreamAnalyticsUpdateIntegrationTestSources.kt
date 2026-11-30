package com.noctuai.integrationtest.sources

import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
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
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.MonitoringZoneDTO
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.integrationtest.collection.createDefaultFallDetectionAnalyticsSettingsDTO
import com.noctuai.integrationtest.collection.createDefaultFireBasedAnalyticsSettingsDTO
import com.noctuai.integrationtest.collection.createDefaultFlareInspectionAnalyticsSettingsDTO
import com.noctuai.integrationtest.collection.createDefaultIntruderDetectionAnalyticsSettingsDTO
import com.noctuai.integrationtest.collection.createDefaultPPEAnalyticsSettingsDTO
import com.noctuai.integrationtest.collection.toNestedArraysVpaZoneSettings
import com.noctuai.integrationtest.collection.toVpaZoneSettings
import com.noctuai.loadbalancer.kafka.model.settings.AnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FallDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FireBasedAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionSettingsMonitoringZone
import com.noctuai.loadbalancer.kafka.model.settings.IntruderDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PPEAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PointAsArrayDTO
import com.noctuai.loadbalancer.kafka.model.settings.RoiRectangleDTO
import com.noctuai.loadbalancer.kafka.model.settings.VPAMonitoringZone
import com.noctuai.loadbalancer.mapper.toDTO
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.math.BigDecimal
import java.util.UUID

object StreamAnalyticsUpdateIntegrationTestSources {

    fun sources() = listOf(
        fireSmokeInput(),
        fireSmokeTunnelInput(),
        fallDetectionInput(),
        ppeAnalyticsInput(),
        flareInspectionInput(),
        intruderDetectionInput()
    )

    private fun fireSmokeTunnelInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.FireSmokeTunnel
        val updateRequest = FireBasedAnalyticsUpdateDTO(
            fireThreshold = BigDecimal.valueOf(0.1),
            smokeThreshold = BigDecimal.valueOf(0.9),
            roi = listOf(Point(0.2, 0.2), Point(0.8, 0.8)),
            type = analyticsType
        )
        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultFireBasedAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(analyticsType.name, source)
    }

    private fun fireSmokeInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.FireSmoke
        val updateRequest = FireBasedAnalyticsUpdateDTO(
            fireThreshold = BigDecimal.valueOf(0.1),
            smokeThreshold = BigDecimal.valueOf(0.9),
            roi = listOf(Point(0.2, 0.2), Point(0.8, 0.8)),
            type = analyticsType
        )
        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultFireBasedAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(analyticsType.name, source)
    }

    private fun fallDetectionInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.FallDetection
        val newInclusionZones = listOf(
            Zone(
                points = listOf(
                    Point(0.4, 0.4),
                    Point(0.5, 0.5),
                    Point(0.4, 0.6)
                )
            ),
            Zone(
                points = listOf(
                    Point(0.1, 0.1),
                    Point(0.1, 0.15),
                    Point(0.3, 0.2),
                    Point(0.4, 0.2),
                    Point(0.4, 0.1)
                )
            )
        )
        val newExclusionZones = listOf(
            Zone(
                points = listOf(
                    Point(0.4, 0.4),
                    Point(0.5, 0.5),
                    Point(0.4, 0.6)
                )
            ),
            Zone(
                points = listOf(
                    Point(0.1, 0.1),
                    Point(0.1, 0.15),
                    Point(0.3, 0.1)
                )
            )
        )
        val updateRequest = FallDetectionAnalyticsUpdateDTO(
            threshold = BigDecimal.valueOf(0.1),
            detectorThreshold = BigDecimal.valueOf(0.9),
            inclusionZones = newInclusionZones,
            exclusionZones = newExclusionZones
        )
        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultFallDetectionAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(analyticsType.name, source)
    }

    private fun ppeAnalyticsInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.PPE

        val inclusionZones = listOf(
            Zone(
                points = listOf(
                    Point(0.4, 0.4),
                    Point(0.5, 0.5),
                    Point(0.4, 0.6),
                    Point(0.7, 0.9),
                    Point(0.7, 0.4)
                )
            ),
            Zone(
                points = listOf(
                    Point(0.1, 0.1),
                    Point(0.1, 0.15),
                    Point(0.3, 0.1)
                )
            )
        )

        val exclusionZones = listOf(
            Zone(
                points = listOf(
                    Point(0.1, 0.2),
                    Point(0.3, 0.4),
                    Point(0.8, 0.3)
                )
            ),
            Zone(
                points = listOf(
                    Point(0.1, 0.1),
                    Point(0.1, 0.15),
                    Point(0.3, 0.1)
                )
            )
        )
        val updateRequest = PPEAnalyticsUpdateDTO(
            hardHatThreshold = BigDecimal.valueOf(0.1),
            vestThreshold = BigDecimal.valueOf(0.3),
            detectorThreshold = BigDecimal.valueOf(0.9),
            inclusionZones = inclusionZones,
            exclusionZones = exclusionZones,
            trackedItems = PPETrackedItemsDTO(isVestTracked = true, isHardHatTracked = true)
        )

        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultPPEAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(AnalyticsType.PPE.name, source)
    }

    private fun flareInspectionInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.FlareInspection

        val updateRequest = FlareInspectionAnalyticsUpdateDTO(
            fireThreshold = BigDecimal.valueOf(0.1),
            smokeThreshold = BigDecimal.valueOf(0.9),
            monitoringZones = listOf(
                MonitoringZoneDTO(
                    id = UUID.randomUUID(),
                    zoneRectangle = listOf(Point(0.2, 0.3), Point(0.5, 0.75))
                )
            )
        )

        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultFlareInspectionAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(analyticsType.name, source)
    }

    private fun intruderDetectionInput(): Named<AnalyticsIntegrationTestInput> {
        val analyticsType = AnalyticsType.IntruderDetection

        val inclusionZones = listOf(
            Zone(
                points = listOf(
                    Point(0.4, 0.4),
                    Point(0.5, 0.5),
                    Point(0.4, 0.6),
                    Point(0.7, 0.9),
                    Point(0.7, 0.4)
                )
            ),
            Zone(
                points = listOf(
                    Point(0.1, 0.1),
                    Point(0.1, 0.15),
                    Point(0.3, 0.1)
                )
            )
        )
        val updateRequest = IntruderDetectionAnalyticsUpdateDTO(
            inclusionZones = inclusionZones,
            intruderDetectionThreshold = randomFloat(0.1f, 1f).toOutputBigDecimal()
        )

        val source = AnalyticsIntegrationTestInput(
            analyticsType = analyticsType,
            analyticsUpdateRequestDTO = updateRequest,
            expectedAnalyticsResponse = updateRequest.toResponseDTO(),
            expectedAnalyticsSettingsOnStreamCreation = createDefaultIntruderDetectionAnalyticsSettingsDTO(),
            expectedAnalyticsSettingsOnAnalyticsUpdate = updateRequest.toVpaSettings()
        )
        return named(analyticsType.name, source)
    }

    data class AnalyticsIntegrationTestInput(
        val analyticsType: AnalyticsType,
        val analyticsUpdateRequestDTO: AnalyticsUpdateDTO,
        val expectedAnalyticsResponse: AnalyticsDTO,
        val expectedAnalyticsSettingsOnStreamCreation: AnalyticsSettingsDTO,
        val expectedAnalyticsSettingsOnAnalyticsUpdate: AnalyticsSettingsDTO
    )

    private fun List<Point>.toVpaRoiRectangle(): RoiRectangleDTO {
        val topLeftPoint = first()
        val bottomRightPoint = last()
        return RoiRectangleDTO(
            topLeft = PointAsArrayDTO(topLeftPoint.x, topLeftPoint.y),
            bottomRight = PointAsArrayDTO(bottomRightPoint.x, bottomRightPoint.y)
        )
    }

    private fun FireBasedAnalyticsUpdateDTO.toVpaSettings() = FireBasedAnalyticsSettingsDTO(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        roiRectangle = roi.toVpaRoiRectangle()
    )

    private fun FallDetectionAnalyticsUpdateDTO.toVpaSettings() = FallDetectionAnalyticsSettingsDTO(
        fallThreshold = threshold,
        detectionThreshold = detectorThreshold,
        inclusionZones = inclusionZones.toNestedArraysVpaZoneSettings(),
        exclusionZones = exclusionZones.toNestedArraysVpaZoneSettings()
    )

    private fun PPEAnalyticsUpdateDTO.toVpaSettings() = PPEAnalyticsSettingsDTO(
        personDetectionThreshold = detectorThreshold,
        vestThreshold = vestThreshold,
        hatThreshold = hardHatThreshold,
        inclusionZones = inclusionZones.toNestedArraysVpaZoneSettings(),
        exclusionZones = exclusionZones.toNestedArraysVpaZoneSettings()
    )

    private fun FlareInspectionAnalyticsUpdateDTO.toVpaSettings() = FlareInspectionAnalyticsSettingsDTO(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        monitoringZones = monitoringZones.toMonitoringZonesSettingsMap()
    )

    private fun IntruderDetectionAnalyticsUpdateDTO.toVpaSettings() = IntruderDetectionAnalyticsSettingsDTO(
        intruderDetectionThreshold = intruderDetectionThreshold,
        inclusionZones = inclusionZones.toVpaZoneSettings()
    )

    private fun List<MonitoringZoneDTO>.toMonitoringZonesSettingsMap() = associate {
        it.id.toString() to FlareInspectionSettingsMonitoringZone(
            roiRectangle = VPAMonitoringZone(
                topLeft = it.zoneRectangle.first().toDTO(),
                bottomRight = it.zoneRectangle.last().toDTO()
            )
        )
    }

    private fun FireBasedAnalyticsUpdateDTO.toResponseDTO() = FireBasedAnalyticsDTO(
        type = type,
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        roi = roi
    )

    private fun FallDetectionAnalyticsUpdateDTO.toResponseDTO() = FallDetectionAnalyticsDTO(
        threshold = threshold,
        detectorThreshold = detectorThreshold,
        inclusionZones = inclusionZones,
        exclusionZones = exclusionZones
    )

    private fun PPEAnalyticsUpdateDTO.toResponseDTO() = PPEAnalyticsDTO(
        hardHatThreshold = hardHatThreshold,
        vestThreshold = vestThreshold,
        detectorThreshold = detectorThreshold,
        inclusionZones = inclusionZones,
        exclusionZones = exclusionZones,
        trackedItems = trackedItems
    )

    private fun FlareInspectionAnalyticsUpdateDTO.toResponseDTO() = FlareInspectionAnalyticsDTO(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold,
        monitoringZones = monitoringZones
    )

    private fun IntruderDetectionAnalyticsUpdateDTO.toResponseDTO() = IntruderDetectionAnalyticsDTO(
        intruderDetectionThreshold = intruderDetectionThreshold,
        inclusionZones = inclusionZones
    )
}
