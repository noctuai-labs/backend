package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import java.math.BigDecimal
import java.time.OffsetDateTime

data class FallDetectionKafkaEventDTO(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    override val vpaStreamId: String,
    val fallThreshold: BigDecimal,
    val isFallDetected: Boolean,
    val fallConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int,
    override val telemetryTimestamp: OffsetDateTime
) : KafkaAlarmingEventDTO {
    override val eventType = EventType.FALLEN
}
