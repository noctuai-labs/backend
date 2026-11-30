package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import java.time.OffsetDateTime

sealed interface KafkaAlarmingEventDTO {
    val alarmId: String
    val state: ActiveAlarmingEventState
    val streamId: String
    val vpaStreamId: String
    val telemetryTimestamp: OffsetDateTime
    val eventType: EventType
    val analyticsType get() = eventType.analyticsType
}

data class KafkaAlarmEndedDTO(
    val alarmId: String,
    val endTimestamp: OffsetDateTime
)
