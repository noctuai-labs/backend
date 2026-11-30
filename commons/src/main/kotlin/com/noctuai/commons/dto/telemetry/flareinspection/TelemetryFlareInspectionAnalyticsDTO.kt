package com.noctuai.commons.dto.telemetry.flareinspection

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.math.BigDecimal

data class TelemetryFlareInspectionAnalyticsDTO(
    val value: TelemetryFlareInspectionValueDTO,
    val settings: TelemetryFlareInspectionSettingsDTO? = null
)

data class TelemetryFlareInspectionSettingsDTO(
    val monitoringZones: Map<String, TelemetryFlareInspectionZoneSettingsDTO>,
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal
)

data class TelemetryFlareInspectionZoneSettingsDTO(
    @JsonProperty("roiRect")
    val roiRectangle: TelemetryBoundingBoxDTO
)

data class TelemetryFlareInspectionValueDTO(
    val monitoringZones: Map<String, TelemetryFlareInspectionZoneValueDTO>
)

data class TelemetryFlareInspectionZoneValueDTO(
    val fire: TelemetryFlareInspectionFireSmokeValueDTO,
    val smoke: TelemetryFlareInspectionFireSmokeValueDTO
)

data class TelemetryFlareInspectionFireSmokeValueDTO(
    val status: TelemetryFlareInspectionFireSmokeStatus,
    val confidence: Float,
    val bbox: TelemetryBoundingBoxDTO?
)

enum class TelemetryFlareInspectionFireSmokeStatus { DETECTED, NOT_DETECTED }
