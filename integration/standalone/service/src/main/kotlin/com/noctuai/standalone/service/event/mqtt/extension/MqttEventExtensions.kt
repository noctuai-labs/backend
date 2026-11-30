package com.noctuai.standalone.service.event.mqtt.extension

import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionReportingEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionReportingEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.standalone.service.event.common.toBoundingBoxInEvent
import com.noctuai.standalone.service.event.mqtt.model.FallDetectionMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.FireEventResultDTO
import com.noctuai.standalone.service.event.mqtt.model.FireSmokeEventResultDTO
import com.noctuai.standalone.service.event.mqtt.model.FireSmokeEventSettingsDTO
import com.noctuai.standalone.service.event.mqtt.model.FireSmokeMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.FlareInspectionReportingMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.IntruderDetectionMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.IntruderDetectionReportingMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.PPEMissingItemMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.model.SmokeEventResultDTO

fun FallDetectionEventData.toMqttEventDTO(streamName: String) = FallDetectionMqttEventDTO(
    streamName = streamName,
    streamId = streamId,
    fallThreshold = smoothingResult.detectionThreshold.toOutputBigDecimal(),
    isFallDetected = smoothingResult.isFallDetected,
    fallConfidence = smoothingResult.currentFallConfidence.toOutputBigDecimal(),
    numberOfPeopleOnFrame = telemetry.detectedPeople.size,
    timestamp = telemetry.timestamp
)

fun PPEEventData.toMqttEventDTO(streamName: String) = PPEMissingItemMqttEventDTO(
    streamName = streamName,
    missingItemType = missingItemType,
    personId = personId,
    detectionBox = detectionBox.toBoundingBoxInEvent(),
    personDetectionConfidence = personDetectionConfidence.toOutputBigDecimal(),
    itemDetectionConfidence = itemDetectionConfidence.toOutputBigDecimal(),
    timestamp = telemetryTimestamp
)

fun FlareInspectionReportingEventData.toMqttEventDTO() = FlareInspectionReportingMqttEventDTO(
    reportId = id,
    streamId = streamId,
    zoneId = zoneId,
    eventType = eventType,
    cumulatedTimeEventOccurredWithinFrameSeconds = cumulatedTimeEventOccurrence.inWholeSeconds.toInt(),
    currentFireThreshold = currentFireThreshold.toOutputBigDecimal(),
    currentSmokeThreshold = currentSmokeThreshold.toOutputBigDecimal(),
    analysisIntervalSeconds = analysisIntervalSeconds,
    analysedTimeFrameEnd = analysedTimeFrameEnd,
    analysedTimeFrameStart = analysedTimeFrameStart
)

fun IntruderDetectionReportingEventData.toMqttEventDTO() = IntruderDetectionReportingMqttEventDTO(
    reportId = id,
    streamId = streamId,
    streamName = streamName,
    analysedTimeFrameStart = analysedTimeFrameStart,
    analysedTimeFrameEnd = analysedTimeFrameEnd,
    cumulatedTimeEventOccurredWithinFrameSeconds = cumulatedTimeEventOccurrence.inWholeSeconds.toInt(),
    currentIntrusionThreshold = currentIntrusionThreshold.toOutputBigDecimal(),
    analysisIntervalSeconds = analysisIntervalSeconds
)

fun FireSmokeEventData.toMqttEventDTO(streamName: String) = FireSmokeMqttEventDTO(
    settings = getFireSmokeEventSettings(),
    event = getFireSmokeEventResult(),
    streamName = streamName,
    timestamp = telemetry.timestamp,
    streamId = streamId
)

fun IntruderDetectionEventData.toMqttEventDTO(streamName: String) = IntruderDetectionMqttEventDTO(
    streamId = streamId,
    streamName = streamName,
    timestamp = timestamp,
    detectionConfidence = smoothingResult.detectionConfidence.toOutputBigDecimal(),
    intruderDetectionThreshold = smoothingResult.detectionThreshold.toOutputBigDecimal()
)

private fun FireSmokeEventData.getFireSmokeEventSettings() =
    when (eventType) {
        FireSmokeEventType.FIRE, FireSmokeEventType.FIRE_TUNNEL -> FireSmokeEventSettingsDTO(fireThreshold = telemetry.settings?.fireThreshold)
        FireSmokeEventType.SMOKE, FireSmokeEventType.SMOKE_TUNNEL -> FireSmokeEventSettingsDTO(smokeThreshold = telemetry.settings?.smokeThreshold)
    }

private fun FireSmokeEventData.getFireSmokeEventResult(): FireSmokeEventResultDTO = when (eventType) {
    FireSmokeEventType.FIRE, FireSmokeEventType.FIRE_TUNNEL -> FireEventResultDTO(
        fireConfidence = telemetry.fire.confidence.toOutputBigDecimal(),
        fireStatus = telemetry.fire.status
    )

    FireSmokeEventType.SMOKE, FireSmokeEventType.SMOKE_TUNNEL -> SmokeEventResultDTO(
        smokeConfidence = telemetry.smoke.confidence.toOutputBigDecimal(),
        smokeStatus = telemetry.smoke.status
    )
}
