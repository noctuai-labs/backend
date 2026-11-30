package com.noctuai.commons.dto.telemetry

import com.fasterxml.jackson.annotation.JsonProperty
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitAnalyticsDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeAnalyticsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEAnalyticsDTO

data class TelemetryAnalyticsDTO(
    val bedExit: TelemetryBedExitAnalyticsDTO? = null,

    @JsonProperty("firesmoke")
    val fireSmoke: TelemetryFireSmokeAnalyticsDTO? = null,

    @JsonProperty("tunnelFiresmoke")
    val fireSmokeTunnel: TelemetryFireSmokeAnalyticsDTO? = null,

    val ppe: TelemetryPPEAnalyticsDTO? = null,

    @JsonProperty("falldetection")
    val fallDetection: TelemetryFallDetectionAnalyticsDTO? = null,

    @JsonProperty("flareinspection") val flareInspection: TelemetryFlareInspectionAnalyticsDTO? = null,

    val intruderDetection: TelemetryIntruderDetectionAnalyticsDTO? = null
)
