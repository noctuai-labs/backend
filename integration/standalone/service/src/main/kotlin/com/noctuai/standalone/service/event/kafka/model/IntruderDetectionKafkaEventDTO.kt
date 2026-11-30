package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import java.math.BigDecimal
import java.time.OffsetDateTime

data class IntruderDetectionKafkaEventDTO(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    override val vpaStreamId: String,
    override val telemetryTimestamp: OffsetDateTime,
    val detectionConfidence: BigDecimal,
    val detectionThreshold: BigDecimal
) : KafkaAlarmingEventDTO {
    override val eventType = EventType.INTRUDER_DETECTION
}
