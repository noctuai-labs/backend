package com.noctuai.eventprocessor.model.intruderdetection

import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.ReportingEventData
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration

data class IntruderDetectionReportingEventData(
    override val id: UUID = UUID.randomUUID(),
    override val streamId: String,
    override val analysedTimeFrameStart: OffsetDateTime,
    override val analysedTimeFrameEnd: OffsetDateTime,
    val cumulatedTimeEventOccurrence: Duration,
    val currentIntrusionThreshold: BigDecimal,
    val analysisIntervalSeconds: Int,
    val streamName: String
) : ReportingEventData {
    val eventType = EventType.INTRUDER_DETECTION
}
