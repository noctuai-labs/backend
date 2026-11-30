package com.noctuai.eventprocessor.model.ppe

import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.types.BoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import java.time.OffsetDateTime
import java.util.UUID

data class PPEEventData(
    override val alarmId: String,
    override val streamId: String,
    override val state: ActiveAlarmingEventState,
    val missingItemType: PPETrackedItem,
    val personId: String,
    val detectionBox: BoundingBox,
    val personDetectionConfidence: Float,
    val itemDetectionConfidence: Float,
    val telemetryTimestamp: OffsetDateTime,
    override val id: UUID = UUID.randomUUID()
) : AlarmingEventData.Active
