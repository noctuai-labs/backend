package com.noctuai.standalone.service.event.mqtt.model

import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

data class FlareInspectionReportingMqttEventDTO(
    val reportId: UUID,
    val streamId: String,
    val zoneId: String,
    val eventType: FlareInspectionEventType,
    val cumulatedTimeEventOccurredWithinFrameSeconds: Int,
    val currentFireThreshold: BigDecimal,
    val currentSmokeThreshold: BigDecimal,
    val analysisIntervalSeconds: Int,
    val analysedTimeFrameStart: OffsetDateTime,
    val analysedTimeFrameEnd: OffsetDateTime
)
