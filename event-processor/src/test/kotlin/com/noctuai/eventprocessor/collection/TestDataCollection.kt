package com.noctuai.eventprocessor.collection

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.dto.telemetry.TelemetryAnalyticsDTO
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionIntruderDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionSettingsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionValueDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEItemDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.PPEAnalyticsAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeValue
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.service.intruderdetection.IntruderDetectionSmoothingResult
import com.noctuai.eventprocessor.sources.IntruderDetectionSingleTelemetryInput
import com.noctuai.persistence.generators.TelemetryProvider
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import io.mockk.every
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.times

fun prepareSampleBedExitTelemetry(
    streamId: String,
    occupied: Int,
    unoccupied: Int,
    telemetryTimestamp: OffsetDateTime = OffsetDateTime.now()
): BedExitTelemetry = BedExitTelemetry(
    streamId = streamId,
    bedsState = TelemetryBedsState(
        occupiedBedsCount = occupied,
        unoccupiedBedsCount = unoccupied
    ),
    telemetryData = TelemetryProvider.generateTelemetryDTO(
        streamId = streamId,
        timestamp = telemetryTimestamp
    )
)

fun createTestPPEDetectionSettings(
    trackedItems: Set<PPETrackedItem> = enumSetOf(PPETrackedItem.HARD_HAT, PPETrackedItem.VEST)
) = PPEAnalyticsAnalyticsDetectionSettingsCache(
    hatThreshold = BigDecimal("0.5"),
    vestThreshold = BigDecimal("0.5"),
    personThreshold = BigDecimal("0.5"),
    trackedItems = trackedItems
)

fun createRandomTelemetry(
    streamId: String,
    timestamp: OffsetDateTime = OffsetDateTime.now(),
    includePPE: Boolean = false,
    includeFallDetection: Boolean = false,
    includeFireSmoke: Boolean = false
): TelemetryDTO {
    val fallDetection = when (includeFallDetection) {
        true -> createRandomFallDetectionInstruction()
        false -> TelemetryProvider.FallDetectionInstruction(enabled = false)
    }
    val ppe = when (includePPE) {
        true -> createRandomPPEInstruction()
        false -> TelemetryProvider.PPEInstruction(enabled = false)
    }
    val fireSmoke = when (includeFireSmoke) {
        true -> createRandomFireInstruction()
        false -> TelemetryProvider.FireInstruction(enabled = false)
    }
    return TelemetryProvider.generateTelemetryDTO(
        streamId = streamId,
        timestamp = timestamp,
        instruction = TelemetryProvider.TelemetryInstruction(
            fallDetection = fallDetection,
            ppe = ppe,
            fireSmoke = fireSmoke
        )
    )
}

fun createRandomPPEPersonTelemetry(
    personId: Long,
    hardHatStatus: TelemetryPPEStatus,
    vestStatus: TelemetryPPEStatus
) = TelemetryPPEPersonDTO(
    id = personId,
    bbox = createRandomBoundingBox(),
    detectionConfidence = Random.nextFloat(),
    hardHat = TelemetryPPEItemDTO(
        status = hardHatStatus,
        detectionConfidence = Random.nextFloat()
    ),
    vest = TelemetryPPEItemDTO(
        status = vestStatus,
        detectionConfidence = Random.nextFloat()
    )
)

private fun createRandomFireInstruction() = TelemetryProvider.FireInstruction(
    true,
    fireStatus = TelemetryFireSmokeStatus.entries.random(),
    smokeStatus = TelemetryFireSmokeStatus.entries.random(),
    fireConfidence = Random.nextFloat(),
    smokeConfidence = Random.nextFloat(),
    settings = TelemetryFireSmokeSettingsDTO(
        fireThreshold = Random.nextFloat().toBigDecimal(),
        smokeThreshold = Random.nextFloat().toBigDecimal()
    )
)

private fun createRandomPPEInstruction() = TelemetryProvider.PPEInstruction(
    enabled = true,
    people = List(Random.nextInt(10)) {
        TelemetryProvider.PPEPersonInstruction(
            hatStatus = TelemetryPPEStatus.entries.random(),
            hatConfidence = Random.nextFloat(),
            vestStatus = TelemetryPPEStatus.entries.random(),
            vestConfidence = Random.nextFloat(),
            personConfidence = Random.nextFloat()
        )
    }
)

private fun createRandomFallDetectionInstruction() = TelemetryProvider.FallDetectionInstruction(
    enabled = true,
    postures = List(Random.nextInt(10)) { TelemetryFallDetectionPostureType.entries.random() }
)

fun createFlareInspectionTelemetryDTO(
    streamId: String,
    timestamp: OffsetDateTime,
    zones: List<FlareInspectionSimpleZone>
) = TelemetryProvider.generateTelemetryDTO(
    streamId = streamId,
    timestamp = timestamp,
    instruction = TelemetryProvider.TelemetryInstruction(
        flareInspection = TelemetryProvider.FlareInspectionInstruction(
            enabled = true,
            monitoringZones = zones.map {
                TelemetryProvider.FlareInspectionZoneInstruction(
                    fire = it.fire.toInstruction(),
                    smoke = it.smoke.toInstruction(),
                    customZoneId = it.zoneId
                )
            }
        )
    )
)

fun getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCacheMock: StreamVpaIdCache): Pair<String, String> {
    val streamId = UUID.randomUUID().toString()
    val vpaStreamId = UUID.randomUUID().toString()
    every { streamVpaIdCacheMock.getCorrespondingVpaStreamId(streamId) } returns vpaStreamId
    every { streamVpaIdCacheMock.getCorrespondingStreamId(vpaStreamId) } returns streamId
    return streamId to vpaStreamId
}

fun createFlareInspectionTelemetry(
    streamId: String,
    timestamp: OffsetDateTime,
    zones: List<FlareInspectionSimpleZone>
): FlareInspectionTelemetry {
    val telemetryDTO = createFlareInspectionTelemetryDTO(streamId, timestamp, zones)
    return FlareInspectionTelemetry(
        streamId = telemetryDTO.streamId,
        timestamp = telemetryDTO.timestamp,
        monitoringZones = telemetryDTO.analytics.flareInspection!!.value.monitoringZones
    )
}

fun createFireSmokeTelemetry(
    streamId: String,
    analyticsType: FireSmokeAnalyticsType,
    fireStatus: TelemetryFireSmokeStatus,
    smokeStatus: TelemetryFireSmokeStatus,
    timestamp: OffsetDateTime = OffsetDateTime.now()
): FireSmokeTelemetry {
    val fireThreshold = randomFloat(0.1f, 0.9f)
    val smokeThreshold = randomFloat(0.1f, 0.9f)
    return FireSmokeTelemetry(
        streamId = streamId,
        timestamp = timestamp,
        analyticsType = analyticsType,
        fire = FireSmokeValue(
            status = fireStatus,
            confidence = when (fireStatus) {
                TelemetryFireSmokeStatus.DETECTED -> fireThreshold + 0.5f
                TelemetryFireSmokeStatus.NOT_DETECTED -> fireThreshold - 0.5f
            }
        ),
        smoke = FireSmokeValue(
            status = smokeStatus,
            confidence = when (smokeStatus) {
                TelemetryFireSmokeStatus.DETECTED -> smokeThreshold + 0.5f
                TelemetryFireSmokeStatus.NOT_DETECTED -> smokeThreshold - 0.5f
            }
        ),
        settings = TelemetryFireSmokeSettingsDTO(
            fireThreshold = fireThreshold.toOutputBigDecimal(),
            smokeThreshold = smokeThreshold.toOutputBigDecimal()
        )
    )
}

inline fun createIntruderDetectionTelemetryInputs(
    count: Int,
    streamId: String,
    detectionThreshold: Float,
    instructionDetectedMapping: (telemetryIndex: Int) -> Boolean
): List<IntruderDetectionSingleTelemetryInput> {
    val initialTelemetryTimestamp = OffsetDateTime.now()
    return List(count) {
        IntruderDetectionSingleTelemetryInput(
            telemetry = IntruderDetectionTelemetry(
                streamId = streamId,
                timestamp = initialTelemetryTimestamp + it.seconds,
                intruders = List(Random.nextInt(1..5)) {
                    TelemetryIntruderDetectionIntruderDTO(
                        Random.nextFloat(),
                        createRandomBoundingBox()
                    )
                },
                numberOfPeopleOnFrame = Random.nextInt(5..10)
            ),
            smoothingResult = IntruderDetectionSmoothingResult(
                detectionConfidence = when (instructionDetectedMapping(it)) {
                    true -> randomFloat(detectionThreshold, 1f)
                    false -> randomFloat(0f, detectionThreshold)
                },
                detectionThreshold = detectionThreshold
            )
        )
    }
}

inline fun createIntruderDetectionTelemetries(
    streamId: String,
    numberOfTelemetries: Int,
    confidenceFunction: () -> Float,
    initialTimestamp: OffsetDateTime = OffsetDateTime.now(),
    timeDeltaBetweenTelemetries: Duration = 1.seconds
): List<TelemetryDTO> = List(numberOfTelemetries) {
    TelemetryDTO(
        streamId = streamId,
        analytics = TelemetryAnalyticsDTO(
            intruderDetection = TelemetryIntruderDetectionAnalyticsDTO(
                settings = TelemetryIntruderDetectionSettingsDTO(IntruderDetectionAnalytics.DEFAULT_INTRUDER_DETECTION_THRESHOLD),
                value = TelemetryIntruderDetectionValueDTO(
                    intruders = List(Random.nextInt(1..5)) {
                        TelemetryIntruderDetectionIntruderDTO(
                            confidenceFunction(),
                            createRandomBoundingBox()
                        )
                    },
                    others = List(Random.nextInt(1..10)) {
                        TelemetryIntruderDetectionIntruderDTO(
                            Random.nextFloat(),
                            createRandomBoundingBox()
                        )
                    }
                )
            )
        ),
        timestamp = initialTimestamp + it * timeDeltaBetweenTelemetries
    )
}

data class FlareInspectionSimpleZone(
    val zoneId: String,
    val fire: FlareInspectionFireSmokeValue,
    val smoke: FlareInspectionFireSmokeValue
)

data class FlareInspectionFireSmokeValue(
    val status: TelemetryFlareInspectionFireSmokeStatus,
    val confidence: Float = Random.nextFloat()
)

private fun FlareInspectionFireSmokeValue.toInstruction() = when (this.status) {
    TelemetryFlareInspectionFireSmokeStatus.DETECTED ->
        TelemetryProvider.FlareInspectionFireSmokeInstruction.Detected(confidence)

    TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED ->
        TelemetryProvider.FlareInspectionFireSmokeInstruction.NotDetected(confidence)
}
