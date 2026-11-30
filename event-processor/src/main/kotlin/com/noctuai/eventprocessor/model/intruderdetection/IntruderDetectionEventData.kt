package com.noctuai.eventprocessor.model.intruderdetection

import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.service.intruderdetection.IntruderDetectionSmoothingResult
import java.time.OffsetDateTime
import java.util.UUID

data class IntruderDetectionEventData(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    val timestamp: OffsetDateTime,
    val smoothingResult: IntruderDetectionSmoothingResult,
    override val id: UUID = UUID.randomUUID()
) : AlarmingEventData.Active
