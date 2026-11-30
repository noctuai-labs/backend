package com.noctuai.eventprocessor.model.firesmoke

import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.ReportingEventData
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

data class FireSmokeReportingEventData(
    override val streamId: String,
    val streamName: String,
    val eventType: EventType,
    val cumulatedTimeEventOccurredWithinFrameSeconds: Long,
    val currentFireThreshold: BigDecimal,
    val currentSmokeThreshold: BigDecimal,
    val analysisIntervalSeconds: Int,
    override val id: UUID = UUID.randomUUID(),
    override val analysedTimeFrameStart: OffsetDateTime,
    override val analysedTimeFrameEnd: OffsetDateTime
) : ReportingEventData
