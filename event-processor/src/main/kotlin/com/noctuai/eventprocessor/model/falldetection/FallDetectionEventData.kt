package com.noctuai.eventprocessor.model.falldetection

import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.service.falldetection.FallDetectionSmoothingResult
import java.util.UUID

data class FallDetectionEventData(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    val telemetry: FallDetectionTelemetry,
    val smoothingResult: FallDetectionSmoothingResult,
    override val id: UUID = UUID.randomUUID()
) : AlarmingEventData.Active
