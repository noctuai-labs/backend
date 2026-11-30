package com.noctuai.eventprocessor.model

import java.time.OffsetDateTime
import java.util.UUID

interface EventData {
    val streamId: String
    val id: UUID
}

interface ReportingEventData : EventData {
    val analysedTimeFrameStart: OffsetDateTime
    val analysedTimeFrameEnd: OffsetDateTime
}

sealed interface AlarmingEventData : EventData {
    val alarmId: String

    interface Active : AlarmingEventData {
        val state: ActiveAlarmingEventState
    }

    data class Ended(
        override val alarmId: String,
        override val streamId: String,
        val endTimestamp: OffsetDateTime,
        override val id: UUID = UUID.randomUUID()
    ) : AlarmingEventData
}

enum class ActiveAlarmingEventState {
    NEW,
    CONTINUED
}
