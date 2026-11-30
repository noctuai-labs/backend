package com.noctuai.eventprocessor.model.flareinspection

import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionZoneValueDTO
import com.noctuai.commons.enums.EventType
import java.time.OffsetDateTime

data class FlareInspectionTelemetry(
    val streamId: String,
    val timestamp: OffsetDateTime,
    val monitoringZones: Map<String, TelemetryFlareInspectionZoneValueDTO>
)

enum class FlareInspectionEventType { FIRE_NOT_DETECTED, SMOKE_DETECTED }

fun FlareInspectionEventType.toPlainEventType() = when (this) {
    FlareInspectionEventType.FIRE_NOT_DETECTED -> EventType.FLARE_FIRE
    FlareInspectionEventType.SMOKE_DETECTED -> EventType.FLARE_SMOKE
}
