package com.noctuai.standalone.service.event.mqtt.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import java.math.BigDecimal
import java.time.OffsetDateTime

data class FireSmokeMqttEventDTO(
    val streamId: String,
    val settings: FireSmokeEventSettingsDTO,
    val event: FireSmokeEventResultDTO,
    val streamName: String,
    val timestamp: OffsetDateTime
)

sealed interface FireSmokeEventResultDTO

data class FireEventResultDTO(
    val fireConfidence: BigDecimal,
    val fireStatus: TelemetryFireSmokeStatus
) : FireSmokeEventResultDTO

data class SmokeEventResultDTO(
    val smokeConfidence: BigDecimal,
    val smokeStatus: TelemetryFireSmokeStatus
) : FireSmokeEventResultDTO

@JsonInclude(JsonInclude.Include.NON_NULL)
data class FireSmokeEventSettingsDTO(
    val fireThreshold: BigDecimal? = null,
    val smokeThreshold: BigDecimal? = null
)
