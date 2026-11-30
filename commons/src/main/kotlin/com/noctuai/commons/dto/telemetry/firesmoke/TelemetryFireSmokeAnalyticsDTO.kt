package com.noctuai.commons.dto.telemetry.firesmoke

import java.math.BigDecimal

data class TelemetryFireSmokeAnalyticsDTO(
    val value: TelemetryFireSmokeResultDTO,
    val settings: TelemetryFireSmokeSettingsDTO? = null
)

data class TelemetryFireSmokeResultDTO(
    val fireConfidence: Float,
    val fireStatus: TelemetryFireSmokeStatus,
    val smokeConfidence: Float,
    val smokeStatus: TelemetryFireSmokeStatus
)

data class TelemetryFireSmokeSettingsDTO(
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal
)

enum class TelemetryFireSmokeStatus { DETECTED, NOT_DETECTED }
