package com.noctuai.eventprocessor.model.flareinspection

import com.noctuai.eventprocessor.model.ReportingEventData
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration

data class FlareInspectionReportingEventData(
    override val id: UUID = UUID.randomUUID(),
    override val streamId: String,
    val zoneId: String,
    val eventType: FlareInspectionEventType,
    val cumulatedTimeEventOccurrence: Duration,
    val currentFireThreshold: BigDecimal,
    val currentSmokeThreshold: BigDecimal,
    val analysisIntervalSeconds: Int,
    override val analysedTimeFrameStart: OffsetDateTime,
    override val analysedTimeFrameEnd: OffsetDateTime
) : ReportingEventData
