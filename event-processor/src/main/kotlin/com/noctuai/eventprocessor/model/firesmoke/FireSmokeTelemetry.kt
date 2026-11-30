package com.noctuai.eventprocessor.model.firesmoke

import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.EventType
import java.time.OffsetDateTime

data class FireSmokeTelemetry(
    val streamId: String,
    val timestamp: OffsetDateTime,
    val analyticsType: FireSmokeAnalyticsType,
    val fire: FireSmokeValue,
    val smoke: FireSmokeValue,
    val settings: TelemetryFireSmokeSettingsDTO?
)

enum class FireSmokeAnalyticsType { FIRE_SMOKE, FIRE_SMOKE_TUNNEL }

fun FireSmokeAnalyticsType.toPlainAnalyticsType() = when (this) {
    FireSmokeAnalyticsType.FIRE_SMOKE -> AnalyticsType.FireSmoke
    FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL -> AnalyticsType.FireSmokeTunnel
}

data class FireSmokeValue(
    val status: TelemetryFireSmokeStatus,
    val confidence: Float
)

enum class FireSmokeEventType { FIRE, SMOKE, FIRE_TUNNEL, SMOKE_TUNNEL }

fun FireSmokeEventType.toPlainEventType() = when (this) {
    FireSmokeEventType.FIRE -> EventType.FIRE
    FireSmokeEventType.SMOKE -> EventType.SMOKE
    FireSmokeEventType.FIRE_TUNNEL -> EventType.FIRE_TUNNEL
    FireSmokeEventType.SMOKE_TUNNEL -> EventType.SMOKE_TUNNEL
}
