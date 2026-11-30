package com.noctuai.standalone.service.event.kafka.extension

import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.toPlainAnalyticsType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.standalone.service.event.common.toBoundingBoxInEvent
import com.noctuai.standalone.service.event.kafka.model.FallDetectionKafkaEventDTO
import com.noctuai.standalone.service.event.kafka.model.FireSmokeKafkaEventDTO
import com.noctuai.standalone.service.event.kafka.model.FlareInspectionKafkaEventDTO
import com.noctuai.standalone.service.event.kafka.model.IntruderDetectionKafkaEventDTO
import com.noctuai.standalone.service.event.kafka.model.KafkaAlarmEndedDTO
import com.noctuai.standalone.service.event.kafka.model.PPEMissingItemKafkaEventDTO

fun FallDetectionEventData.toKafkaEventDTO(vpaStreamId: String) =
    FallDetectionKafkaEventDTO(
        alarmId = alarmId,
        state = state,
        streamId = streamId,
        vpaStreamId = vpaStreamId,
        telemetryTimestamp = telemetry.timestamp,
        fallThreshold = smoothingResult.detectionThreshold.toOutputBigDecimal(),
        isFallDetected = smoothingResult.isFallDetected,
        fallConfidence = smoothingResult.currentFallConfidence.toOutputBigDecimal(),
        numberOfPeopleOnFrame = telemetry.detectedPeople.size
    )

fun PPEEventData.toKafkaEventDTO(vpaStreamId: String) =
    PPEMissingItemKafkaEventDTO(
        alarmId = alarmId,
        state = state,
        streamId = streamId,
        vpaStreamId = vpaStreamId,
        telemetryTimestamp = telemetryTimestamp,
        missingItemType = missingItemType,
        personId = personId,
        detectionBox = detectionBox.toBoundingBoxInEvent(),
        personDetectionConfidence = personDetectionConfidence.toOutputBigDecimal(),
        itemDetectionConfidence = itemDetectionConfidence.toOutputBigDecimal()
    )

fun FlareInspectionEventData.toKafkaEventDTO(vpaStreamId: String) =
    FlareInspectionKafkaEventDTO(
        alarmId = alarmId,
        state = state,
        streamId = streamId,
        vpaStreamId = vpaStreamId,
        telemetryTimestamp = timestamp,
        zoneId = zoneId,
        detectionBox = detectionBox?.toBoundingBoxInEvent(),
        detectionConfidence = detectionConfidence.toOutputBigDecimal(),
        flareInspectionEventType = eventType
    )

fun FireSmokeEventData.toKafkaEventDTO(vpaStreamId: String): FireSmokeKafkaEventDTO {
    val analyticsType = telemetry.analyticsType.toPlainAnalyticsType()
    val detectionConfidence = when (eventType) {
        FireSmokeEventType.FIRE, FireSmokeEventType.FIRE_TUNNEL -> telemetry.fire.confidence
        FireSmokeEventType.SMOKE, FireSmokeEventType.SMOKE_TUNNEL -> telemetry.smoke.confidence
    }

    return FireSmokeKafkaEventDTO(
        alarmId = alarmId,
        state = state,
        streamId = streamId,
        vpaStreamId = vpaStreamId,
        telemetryTimestamp = telemetry.timestamp,
        analyticsType = analyticsType,
        fireSmokeEventType = eventType,
        detectionConfidence = detectionConfidence.toOutputBigDecimal()
    )
}

fun IntruderDetectionEventData.toKafkaEventDTO(vpaStreamId: String) =
    IntruderDetectionKafkaEventDTO(
        alarmId = alarmId,
        state = state,
        streamId = streamId,
        vpaStreamId = vpaStreamId,
        telemetryTimestamp = timestamp,
        detectionConfidence = smoothingResult.detectionConfidence.toOutputBigDecimal(),
        detectionThreshold = smoothingResult.detectionThreshold.toOutputBigDecimal()
    )

fun AlarmingEventData.Ended.toKafkaEventDTO() = KafkaAlarmEndedDTO(
    alarmId = alarmId,
    endTimestamp = endTimestamp
)
