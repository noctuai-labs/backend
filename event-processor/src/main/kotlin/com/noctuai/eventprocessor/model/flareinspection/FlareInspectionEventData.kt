package com.noctuai.eventprocessor.model.flareinspection

import com.noctuai.commons.types.BoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.AlarmingEventData
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

data class FlareInspectionEventData(
    override val alarmId: String,
    override val streamId: String,
    override val state: ActiveAlarmingEventState,
    val zoneId: String,
    val detectionBox: BoundingBox?,
    val detectionConfidence: BigDecimal,
    val eventType: FlareInspectionEventType,
    val timestamp: OffsetDateTime,
    override val id: UUID = UUID.randomUUID()
) : AlarmingEventData.Active
