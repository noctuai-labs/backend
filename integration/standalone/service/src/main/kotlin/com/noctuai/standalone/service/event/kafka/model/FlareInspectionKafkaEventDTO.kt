package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.dto.BoundingBoxDTO
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.flareinspection.toPlainEventType
import java.math.BigDecimal
import java.time.OffsetDateTime

data class FlareInspectionKafkaEventDTO(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    override val vpaStreamId: String,
    override val telemetryTimestamp: OffsetDateTime,
    val zoneId: String,
    val detectionBox: BoundingBoxDTO?,
    val detectionConfidence: BigDecimal,
    val flareInspectionEventType: FlareInspectionEventType
) : KafkaAlarmingEventDTO {
    override val eventType = flareInspectionEventType.toPlainEventType()
}
