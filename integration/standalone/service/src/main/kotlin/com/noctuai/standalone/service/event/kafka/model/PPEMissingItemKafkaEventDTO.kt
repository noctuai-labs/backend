package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.dto.BoundingBoxDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.EventType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import java.math.BigDecimal
import java.time.OffsetDateTime

data class PPEMissingItemKafkaEventDTO(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    override val vpaStreamId: String,
    override val telemetryTimestamp: OffsetDateTime,
    val missingItemType: PPETrackedItem,
    val personId: String,
    val detectionBox: BoundingBoxDTO,
    val personDetectionConfidence: BigDecimal,
    val itemDetectionConfidence: BigDecimal
) : KafkaAlarmingEventDTO {
    override val analyticsType = AnalyticsType.PPE
    override val eventType = when (missingItemType) {
        PPETrackedItem.VEST -> EventType.MISSING_VEST
        PPETrackedItem.HARD_HAT -> EventType.MISSING_HARD_HAT
    }
}
