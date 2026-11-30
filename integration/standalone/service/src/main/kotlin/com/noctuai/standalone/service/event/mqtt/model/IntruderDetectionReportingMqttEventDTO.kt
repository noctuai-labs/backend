package com.noctuai.standalone.service.event.mqtt.model

import com.noctuai.commons.enums.EventType
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

data class IntruderDetectionReportingMqttEventDTO(
    val reportId: UUID,
    val streamId: String,
    val streamName: String,
    val analysedTimeFrameStart: OffsetDateTime,
    val analysedTimeFrameEnd: OffsetDateTime,
    val cumulatedTimeEventOccurredWithinFrameSeconds: Int,
    val currentIntrusionThreshold: BigDecimal,
    val analysisIntervalSeconds: Int
) {
    val eventType = EventType.INTRUDER_DETECTION
}
