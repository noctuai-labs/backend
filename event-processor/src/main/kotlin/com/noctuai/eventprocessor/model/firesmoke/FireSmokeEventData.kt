package com.noctuai.eventprocessor.model.firesmoke

import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import java.util.UUID

data class FireSmokeEventData(
    override val alarmId: String,
    override val streamId: String,
    override val state: ActiveAlarmingEventState,
    val eventType: FireSmokeEventType,
    val telemetry: FireSmokeTelemetry,
    override val id: UUID = UUID.randomUUID()
) : AlarmingEventData.Active
