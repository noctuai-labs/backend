package com.noctuai.eventprocessor.service

import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.types.BoundingBox
import com.noctuai.commons.types.Point
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.extensions.toFallDetectionTelemetryOrNull
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.EventData
import com.noctuai.eventprocessor.model.SampleAnalyticsType
import com.noctuai.eventprocessor.model.bedexit.BedExitEventData
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeValue
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.eventprocessor.service.falldetection.FallDetectionSmoothingResult
import com.noctuai.eventprocessor.service.intruderdetection.IntruderDetectionSmoothingResult
import com.noctuai.persistence.generators.TelemetryProvider
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.UUID

@Service
class SampleEventService(
    private val fallDetectionEventProcessors: List<EventProcessor<FallDetectionEventData>>,
    private val fireSmokeEventProcessors: List<EventProcessor<FireSmokeEventData>>,
    private val flareInspectionEventProcessors: List<EventProcessor<FlareInspectionEventData>>,
    private val bedExitEventProcessors: List<EventProcessor<BedExitEventData>>,
    private val ppeEventProcessors: List<EventProcessor<PPEEventData>>,
    private val intruderDetectionEventProcessors: List<EventProcessor<IntruderDetectionEventData>>
) {

    fun sendSampleEvents(streamId: String, analyticsType: SampleAnalyticsType) {
        when (analyticsType) {
            SampleAnalyticsType.FallDetection -> getFallDetectionEventData(streamId)
                .processByAll(fallDetectionEventProcessors)

            SampleAnalyticsType.BedExit -> getBedExitEventData(streamId).processByAll(bedExitEventProcessors)

            SampleAnalyticsType.FireSmoke, SampleAnalyticsType.FireSmokeTunnel ->
                getFireEventData(streamId, analyticsType).processByAll(fireSmokeEventProcessors)

            SampleAnalyticsType.FlareInspection -> getFlareInspectionEventData(streamId)
                .processByAll(flareInspectionEventProcessors)

            SampleAnalyticsType.PPE -> getPPEEventData(streamId).processByAll(ppeEventProcessors)

            SampleAnalyticsType.IntruderDetection -> getIntruderDetectionEventData(streamId)
                .processByAll(intruderDetectionEventProcessors)
        }
    }

    private fun <T : EventData> T.processByAll(processors: List<EventProcessor<T>>) {
        processors.forEach { it.processEvent(this) }
    }

    private fun getFallDetectionEventData(streamId: String): FallDetectionEventData {
        val telemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = streamId,
            instruction = TelemetryProvider.TelemetryInstruction(
                fallDetection = TelemetryProvider.FallDetectionInstruction(
                    enabled = true,
                    postures = listOf(
                        TelemetryFallDetectionPostureType.FALLEN,
                        TelemetryFallDetectionPostureType.NOT_FALLEN
                    )
                )
            )
        ).toFallDetectionTelemetryOrNull()!!
        return FallDetectionEventData(
            alarmId = UUID.randomUUID().toString(),
            state = ActiveAlarmingEventState.NEW,
            streamId = streamId,
            telemetry = telemetry,
            smoothingResult = FallDetectionSmoothingResult(
                currentFallConfidence = 0.8f,
                detectionThreshold = 0.8f,
                telemetryTimestamp = telemetry.timestamp
            )
        )
    }

    private fun getBedExitEventData(streamId: String) = BedExitEventData(
        streamId = streamId,
        telemetry = BedExitTelemetry(
            streamId = streamId,
            bedsState = TelemetryBedsState(0, 1),
            telemetryData = TelemetryProvider.generateTelemetryDTO(
                streamId = streamId,
                instruction = TelemetryProvider.TelemetryInstruction(
                    bedExit = TelemetryProvider.BedExitInstruction(
                        enabled = true,
                        people = listOf(TelemetryProvider.BedExitPersonInstruction()),
                        beds = listOf(TelemetryProvider.BedExitBedInstruction())
                    )
                )
            )
        )
    )

    private fun getPPEEventData(streamId: String) = PPEEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = streamId,
        missingItemType = PPETrackedItem.VEST,
        personId = UUID.randomUUID().toString(),
        detectionBox = BoundingBox(
            topLeft = Point(0.0, 0.1),
            bottomRight = Point(0.3, 0.7)
        ),
        personDetectionConfidence = 0.8f,
        itemDetectionConfidence = 0.9f,
        telemetryTimestamp = OffsetDateTime.now()
    )

    private fun getFireEventData(streamId: String, analyticsType: SampleAnalyticsType) = FireSmokeEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = streamId,
        telemetry = FireSmokeTelemetry(
            streamId = streamId,
            timestamp = OffsetDateTime.now(),
            analyticsType = if (analyticsType == SampleAnalyticsType.FireSmoke) {
                FireSmokeAnalyticsType.FIRE_SMOKE
            } else {
                FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL
            },
            fire = FireSmokeValue(
                status = TelemetryFireSmokeStatus.DETECTED,
                confidence = 0.8f
            ),
            smoke = FireSmokeValue(
                status = TelemetryFireSmokeStatus.DETECTED,
                confidence = 0.9f
            ),
            settings = TelemetryFireSmokeSettingsDTO(
                fireThreshold = 0.6f.toBigDecimal(),
                smokeThreshold = 0.75f.toBigDecimal()
            )
        ),

        eventType = if (analyticsType == SampleAnalyticsType.FireSmoke) {
            FireSmokeEventType.FIRE
        } else {
            FireSmokeEventType.FIRE_TUNNEL
        }
    )

    private fun getFlareInspectionEventData(streamId: String) = FlareInspectionEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = streamId,
        zoneId = UUID.randomUUID().toString(),
        detectionBox = BoundingBox(
            topLeft = Point(0.0, 0.1),
            bottomRight = Point(0.3, 0.7)
        ),
        detectionConfidence = 0.432f.toOutputBigDecimal(),
        timestamp = OffsetDateTime.now(),
        eventType = FlareInspectionEventType.FIRE_NOT_DETECTED
    )

    private fun getIntruderDetectionEventData(streamId: String) = IntruderDetectionEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = streamId,
        timestamp = OffsetDateTime.now(),
        smoothingResult = IntruderDetectionSmoothingResult(
            detectionConfidence = 0.7f,
            detectionThreshold = 0.5f
        )
    )
}
