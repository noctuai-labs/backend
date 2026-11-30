package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus.DETECTED
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.collection.FlareInspectionFireSmokeValue
import com.noctuai.eventprocessor.collection.FlareInspectionSimpleZone
import com.noctuai.eventprocessor.collection.createFlareInspectionTelemetry
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FlareInspectionFireSmokeStates
import com.noctuai.eventprocessor.model.metadata.FlareInspectionMetadata
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

object FlareInspectionMetadataTestSources {

    fun flareInspectionMetadataSource(): List<Named<FlareInspectionMetadataSource>> = listOf(
        fireAndSmokeNotDetectedInAnyZone(),
        fireAndSmokeDetectedButNotPassingDeadTimeInAnyZone(),
        fireAndSmokeDetectedAndPassingDeadTimeInSomeZonesOnly(),
        fireAndSmokeDetectedButCancelledInSomeZones(),
        fireAndSmokeDetectedButSomeZonesNotPresentInNextTelemetry(),
        fireDetectedInSomeZonesSmokeDetectedInOthersSomeZonesWithoutDetections()
    )

    private fun fireAndSmokeNotDetectedInAnyZone(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(5) { UUID.randomUUID().toString() }
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIds.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(NOT_DETECTED)
                    )
                }
            )
        }
        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIds.size,
                monitoringZoneStates = zoneIds.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Inactive,
                        smoke = DeadTimeEventState.Inactive
                    )
                }
            )
        )

        return named(
            "Fire and Smoke not detected in any zone in ${telemetries.size} telemetries",
            source
        )
    }

    private fun fireAndSmokeDetectedButNotPassingDeadTimeInAnyZone(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(5) { UUID.randomUUID().toString() }
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(delayTimeSeconds) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIds.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(DETECTED),
                        smoke = FlareInspectionFireSmokeValue(DETECTED)
                    )
                }
            )
        }
        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIds.size,
                monitoringZoneStates = zoneIds.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.WithinDeadTime(initialTimestamp),
                        smoke = DeadTimeEventState.WithinDeadTime(initialTimestamp)
                    )
                }
            )
        )

        return named(
            "Fire and Smoke detected in in all zones in ${telemetries.size} telemetries, " +
                "but not passing deadTime of $delayTimeSeconds seconds",
            source
        )
    }

    private fun fireAndSmokeDetectedAndPassingDeadTimeInSomeZonesOnly(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(10) { UUID.randomUUID().toString() }
        val (zoneIdsWithFireSmokeDetected, zoneIdsWithFireSmokeNotDetected) = zoneIds.cutAt(5)
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIdsWithFireSmokeDetected
                    .map { zoneId ->
                        FlareInspectionSimpleZone(
                            zoneId = zoneId,
                            fire = FlareInspectionFireSmokeValue(DETECTED),
                            smoke = FlareInspectionFireSmokeValue(DETECTED)
                        )
                    } + zoneIdsWithFireSmokeNotDetected.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(NOT_DETECTED)
                    )
                }
            )
        }
        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIds.size,
                monitoringZoneStates = zoneIdsWithFireSmokeDetected.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Active,
                        smoke = DeadTimeEventState.Active
                    )
                } + zoneIdsWithFireSmokeNotDetected.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Inactive,
                        smoke = DeadTimeEventState.Inactive
                    )
                }
            )
        )

        return named(
            "Fire and Smoke detected in ${zoneIdsWithFireSmokeDetected.size} zones out of total ${zoneIds.size} " +
                "in ${telemetries.size} telemetries, passing deadTime of $delayTimeSeconds seconds",
            source
        )
    }

    private fun fireAndSmokeDetectedButCancelledInSomeZones(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(10) { UUID.randomUUID().toString() }
        val (zoneIdsMaintainingEventState, zoneIdsHavingCancelledEventStates) = zoneIds.cutAt(6)
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithFireSmokeDetected = List(delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIds.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(DETECTED),
                        smoke = FlareInspectionFireSmokeValue(DETECTED)
                    )
                }
            )
        }
        val telemetryCancellingFireSmokeForSomeZones = createFlareInspectionTelemetry(
            streamId = streamId,
            timestamp = telemetriesWithFireSmokeDetected.last().timestamp + 1.seconds,
            zones = zoneIdsMaintainingEventState.map {
                FlareInspectionSimpleZone(
                    zoneId = it,
                    fire = FlareInspectionFireSmokeValue(DETECTED),
                    smoke = FlareInspectionFireSmokeValue(DETECTED)
                )
            } + zoneIdsHavingCancelledEventStates.map {
                FlareInspectionSimpleZone(
                    zoneId = it,
                    fire = FlareInspectionFireSmokeValue(NOT_DETECTED),
                    smoke = FlareInspectionFireSmokeValue(NOT_DETECTED)
                )
            }
        )
        val allTelemetries = telemetriesWithFireSmokeDetected + telemetryCancellingFireSmokeForSomeZones

        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = allTelemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIds.size,
                monitoringZoneStates = zoneIdsMaintainingEventState.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Active,
                        smoke = DeadTimeEventState.Active
                    )
                } + zoneIdsHavingCancelledEventStates.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Inactive,
                        smoke = DeadTimeEventState.Inactive
                    )
                }
            )
        )

        return named(
            "Fire and Smoke detected and passing deadTime in all zones," +
                " but cancelled in last telemetry for ${zoneIdsHavingCancelledEventStates.size} zones",
            source
        )
    }

    private fun fireAndSmokeDetectedButSomeZonesNotPresentInNextTelemetry(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(10) { UUID.randomUUID().toString() }
        val (zoneIdsRemainingInLastTelemetry, zoneIdsMissingInLastTelemetry) = zoneIds.cutAt(6)
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithFireSmokeDetected = List(delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIds.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId,
                        FlareInspectionFireSmokeValue(DETECTED),
                        FlareInspectionFireSmokeValue(DETECTED)
                    )
                }
            )
        }
        val telemetryWithoutSomePreviouslyPresentZones = createFlareInspectionTelemetry(
            streamId = streamId,
            timestamp = telemetriesWithFireSmokeDetected.last().timestamp + 1.seconds,
            zones = zoneIdsRemainingInLastTelemetry.map { zoneId ->
                FlareInspectionSimpleZone(
                    zoneId = zoneId,
                    fire = FlareInspectionFireSmokeValue(DETECTED),
                    smoke = FlareInspectionFireSmokeValue(DETECTED)
                )
            }
        )
        val allTelemetries = telemetriesWithFireSmokeDetected + telemetryWithoutSomePreviouslyPresentZones

        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = allTelemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIdsRemainingInLastTelemetry.size,
                monitoringZoneStates = zoneIdsRemainingInLastTelemetry.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Active,
                        smoke = DeadTimeEventState.Active
                    )
                }
            )
        )

        return named(
            "Fire and Smoke detected and passing deadTime in all ${zoneIds.size} zones, " +
                "but ${zoneIdsMissingInLastTelemetry.size} of those zones are not present in last telemetry",
            source
        )
    }

    private fun fireDetectedInSomeZonesSmokeDetectedInOthersSomeZonesWithoutDetections(): Named<FlareInspectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val zoneIds = List(12) { UUID.randomUUID().toString() }
        val (zoneIdsWithFireDetected, zoneIdsWithSmokeDetected, zoneIdsWithoutDetections) =
            zoneIds.chunked(zoneIds.size / 3)
        val delayTimeSeconds = 9
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = zoneIdsWithFireDetected.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(DETECTED),
                        smoke = FlareInspectionFireSmokeValue(NOT_DETECTED)
                    )
                } + zoneIdsWithSmokeDetected.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(DETECTED)
                    )
                } + zoneIdsWithoutDetections.map { zoneId ->
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(NOT_DETECTED)
                    )
                }
            )
        }

        val source = FlareInspectionMetadataSource(
            streamId = streamId,
            minEventSeconds = delayTimeSeconds,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FlareInspectionMetadata(
                numberOfZonesForCurrentFrame = zoneIds.size,
                monitoringZoneStates = zoneIdsWithFireDetected.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Active,
                        smoke = DeadTimeEventState.Inactive
                    )
                } + zoneIdsWithSmokeDetected.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Inactive,
                        smoke = DeadTimeEventState.Active
                    )
                } + zoneIdsWithoutDetections.associateWith {
                    FlareInspectionFireSmokeStates(
                        fire = DeadTimeEventState.Inactive,
                        smoke = DeadTimeEventState.Inactive
                    )
                }
            )
        )

        return named(
            "Fire detected and passing deadTime in ${zoneIdsWithFireDetected.size} zones," +
                " smoke detected and passing deadTime in ${zoneIdsWithSmokeDetected.size} zones," +
                " no detections in ${zoneIdsWithoutDetections.size} zones",
            source
        )
    }
}

data class FlareInspectionMetadataSource(
    val streamId: String,
    val minEventSeconds: Int,
    val telemetries: List<FlareInspectionTelemetry>,
    val expectedMetadataAfterProcessing: FlareInspectionMetadata
)

private fun <T> Iterable<T>.cutAt(index: Int) = take(index) to drop(index)
