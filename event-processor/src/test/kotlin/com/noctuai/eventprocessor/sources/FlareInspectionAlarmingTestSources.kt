package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.collection.FlareInspectionFireSmokeValue
import com.noctuai.eventprocessor.collection.FlareInspectionSimpleZone
import com.noctuai.eventprocessor.collection.createFlareInspectionTelemetry
import com.noctuai.eventprocessor.extensions.toBoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

object FlareInspectionAlarmingTestSources {

    fun flareInspectionAlarmingSources() = listOf(
        fireDetectedAndSmokeNotDetected(),
        fireNotDetectedPassingDelayTimeAndSmokeNotDetectedButAfterDelay(),
        fireDetectedAndSmokeDetectedPassingDelayAndCooldownThreeTimes(),
        fireNotDetectedAndSmokeDetectedPassingBothDelayAndCooldown(),
        fireNotDetectedAndSmokeDetectedPassingBothDelayAndCooldownForOneOfOutTwoZones(),
        fireNotDetectedAndSmokeNotDetectedForSeparateZonesPassingDelayAndCooldown()
    )

    private fun fireDetectedAndSmokeNotDetected(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO()
        val zoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(analyticsEventingSettingsDTO.delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }
        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = telemetries,
            expectedSentFlareInspectionAlarmEvents = emptyList()
        )

        return named(
            "Fire detected and smoke not detected in every zone for ${telemetries.size} telemetries" +
                " which causes no sent events ",
            source
        )
    }

    private fun fireNotDetectedPassingDelayTimeAndSmokeNotDetectedButAfterDelay(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO()
        val zoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val initialTelemetries = List(3) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }
        val telemetriesWithUndetectedFire = List(analyticsEventingSettingsDTO.delayTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }
        val expectedFlareEvents = listOf(
            telemetriesWithUndetectedFire.last().toFireEventData(zoneId, isNew = true)
        )
        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = initialTelemetries + telemetriesWithUndetectedFire,
            expectedSentFlareInspectionAlarmEvents = expectedFlareEvents
        )

        return named(
            "Fire was not detected in some zones and smoke not detected in every zone for" +
                " ${telemetriesWithUndetectedFire.size} telemetries which causes fire event to be sents",
            source
        )
    }

    private fun fireDetectedAndSmokeDetectedPassingDelayAndCooldownThreeTimes(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(6, 10)
        val cooldownSeconds = Random.nextInt(2, 5)
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val cooldownPassCount = 3
        val zoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val numberOfTelemetries = 1 + delayTimeSeconds + cooldownSeconds * cooldownPassCount
        val telemetries = List(numberOfTelemetries) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED)
                    )
                )
            )
        }
        val expectedFlareEvents = generateSequence(delayTimeSeconds) { it + cooldownSeconds }
            .take(1 + cooldownPassCount)
            .mapIndexed { index, telemetryIndex ->
                telemetries[telemetryIndex].toSmokeEventData(zoneId, isNew = index == 0)
            }.toList()

        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = telemetries,
            expectedSentFlareInspectionAlarmEvents = expectedFlareEvents
        )

        return named(
            "Fire detected and smoke not detected for longer than combined delay and cooldownTime, " +
                " ${telemetries.size} telemetries which causes ${expectedFlareEvents.size} smoke events to be sent",
            source
        )
    }

    private fun fireNotDetectedAndSmokeDetectedPassingBothDelayAndCooldown(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO()
        val zoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(
            analyticsEventingSettingsDTO.delayTimeSeconds +
                analyticsEventingSettingsDTO.alarmingSettings.nextEventCooldownSeconds +
                1
        ) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = zoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED)
                    )
                )
            )
        }
        val firstEventTelemetry = telemetries[analyticsEventingSettingsDTO.delayTimeSeconds]
        val secondEventTelemetry = telemetries.last()
        val expectedFlareEvents = listOf(
            firstEventTelemetry.toFireEventData(zoneId, isNew = true),
            firstEventTelemetry.toSmokeEventData(zoneId, isNew = true),
            secondEventTelemetry.toFireEventData(zoneId, isNew = false),
            secondEventTelemetry.toSmokeEventData(zoneId, isNew = false)
        )
        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = telemetries,
            expectedSentFlareInspectionAlarmEvents = expectedFlareEvents
        )

        return named(
            "Fire not detected and smoke detected for longer than combined delay and cooldownTime," +
                " ${telemetries.size} telemetries which causes ${expectedFlareEvents.size} flare events to be sent",
            source
        )
    }

    private fun fireNotDetectedAndSmokeDetectedPassingBothDelayAndCooldownForOneOfOutTwoZones(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO()
        val firstZoneId = UUID.randomUUID().toString()
        val secondZoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(
            analyticsEventingSettingsDTO.delayTimeSeconds +
                analyticsEventingSettingsDTO.alarmingSettings.nextEventCooldownSeconds +
                1
        ) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = firstZoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED)
                    ),
                    FlareInspectionSimpleZone(
                        zoneId = secondZoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }
        val firstEventTelemetry = telemetries[analyticsEventingSettingsDTO.delayTimeSeconds]
        val secondEventTelemetry = telemetries.last()
        val expectedFlareEvents = listOf(
            firstEventTelemetry.toFireEventData(firstZoneId, isNew = true),
            firstEventTelemetry.toSmokeEventData(firstZoneId, isNew = true),
            secondEventTelemetry.toFireEventData(firstZoneId, isNew = false),
            secondEventTelemetry.toSmokeEventData(firstZoneId, isNew = false)
        )
        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = telemetries,
            expectedSentFlareInspectionAlarmEvents = expectedFlareEvents
        )

        return named(
            "Fire detected and smoke not detected for longer than combined delay and cooldownTime" +
                " ${telemetries.size} telemetries which causes ${expectedFlareEvents.size} smoke events to be sent",
            source
        )
    }

    private fun fireNotDetectedAndSmokeNotDetectedForSeparateZonesPassingDelayAndCooldown(): Named<FlareInspectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO()
        val firstZoneId = UUID.randomUUID().toString()
        val secondZoneId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(
            analyticsEventingSettingsDTO.delayTimeSeconds +
                analyticsEventingSettingsDTO.alarmingSettings.nextEventCooldownSeconds +
                1
        ) {
            createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = initialTimestamp + it.seconds,
                zones = listOf(
                    FlareInspectionSimpleZone(
                        zoneId = firstZoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    ),
                    FlareInspectionSimpleZone(
                        zoneId = secondZoneId,
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }

        val firstEventTelemetry = telemetries[analyticsEventingSettingsDTO.delayTimeSeconds]
        val secondEventTelemetry = telemetries.last()

        val expectedFlareEvents = listOf(
            firstEventTelemetry.toFireEventData(firstZoneId, isNew = true),
            firstEventTelemetry.toFireEventData(secondZoneId, isNew = true),
            secondEventTelemetry.toFireEventData(firstZoneId, isNew = false),
            secondEventTelemetry.toFireEventData(secondZoneId, isNew = false)
        )
        val source = FlareInspectionAlarmingTestInput(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            telemetries = telemetries,
            expectedSentFlareInspectionAlarmEvents = expectedFlareEvents
        )

        return named(
            "Fire detected and smoke not detected for longer than combined delay and cooldownTime, " +
                "for two separate zones," +
                " ${telemetries.size} telemetries which causes ${expectedFlareEvents.size}" +
                " fire events to be sent",
            source
        )
    }

    private fun FlareInspectionTelemetry.toFireEventData(
        zoneId: String,
        isNew: Boolean
    ) = FlareInspectionEventData(
        alarmId = UUID.randomUUID().toString(),
        state = if (isNew) ActiveAlarmingEventState.NEW else ActiveAlarmingEventState.CONTINUED,
        streamId = streamId,
        zoneId = zoneId,
        detectionBox = monitoringZones[zoneId]!!.fire.bbox?.toBoundingBox(),
        detectionConfidence = monitoringZones[zoneId]!!.fire.confidence.toOutputBigDecimal(),
        eventType = FlareInspectionEventType.FIRE_NOT_DETECTED,
        timestamp = timestamp
    )

    private fun FlareInspectionTelemetry.toSmokeEventData(
        zoneId: String,
        isNew: Boolean
    ) = FlareInspectionEventData(
        alarmId = UUID.randomUUID().toString(),
        state = if (isNew) ActiveAlarmingEventState.NEW else ActiveAlarmingEventState.CONTINUED,
        streamId = streamId,
        zoneId = zoneId,
        detectionBox = monitoringZones[zoneId]!!.smoke.bbox!!.toBoundingBox(),
        detectionConfidence = monitoringZones[zoneId]!!.smoke.confidence.toOutputBigDecimal(),
        eventType = FlareInspectionEventType.SMOKE_DETECTED,
        timestamp = timestamp
    )

    data class FlareInspectionAlarmingTestInput(
        val streamId: String,
        val eventingSettings: AnalyticsEventingSettingsDTO,
        val telemetries: List<FlareInspectionTelemetry>,
        val expectedSentFlareInspectionAlarmEvents: List<FlareInspectionEventData>
    )
}
