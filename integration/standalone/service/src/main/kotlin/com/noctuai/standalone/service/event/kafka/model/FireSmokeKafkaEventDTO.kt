package com.noctuai.standalone.service.event.kafka.model

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.toPlainEventType
import java.math.BigDecimal
import java.time.OffsetDateTime

data class FireSmokeKafkaEventDTO(
    override val alarmId: String,
    override val state: ActiveAlarmingEventState,
    override val streamId: String,
    override val vpaStreamId: String,
    override val telemetryTimestamp: OffsetDateTime,
    override val analyticsType: AnalyticsType,
    val fireSmokeEventType: FireSmokeEventType,
    val detectionConfidence: BigDecimal
) : KafkaAlarmingEventDTO {
    override val eventType = fireSmokeEventType.toPlainEventType()
}
