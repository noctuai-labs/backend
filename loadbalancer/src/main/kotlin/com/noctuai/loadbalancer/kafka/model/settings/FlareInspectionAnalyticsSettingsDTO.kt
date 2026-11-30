package com.noctuai.loadbalancer.kafka.model.settings

import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

private typealias ZoneId = String

data class FlareInspectionAnalyticsSettingsDTO(
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal,
    val monitoringZones: Map<ZoneId, FlareInspectionSettingsMonitoringZone>
) : AnalyticsSettingsDTO

data class FlareInspectionSettingsMonitoringZone(
    @JsonProperty("roiRect")
    val roiRectangle: VPAMonitoringZone
)

data class VPAMonitoringZone(
    val topLeft: PointDTO,
    val bottomRight: PointDTO
)
