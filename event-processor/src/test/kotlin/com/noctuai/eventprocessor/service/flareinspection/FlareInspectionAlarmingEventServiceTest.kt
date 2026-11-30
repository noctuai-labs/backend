package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.collection.FlareInspectionFireSmokeValue
import com.noctuai.eventprocessor.collection.FlareInspectionSimpleZone
import com.noctuai.eventprocessor.collection.createFlareInspectionTelemetry
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.sources.FlareInspectionAlarmingTestSources
import com.noctuai.eventprocessor.sources.FlareInspectionAlarmingTestSources.FlareInspectionAlarmingTestInput
import com.noctuai.eventprocessor.utils.alarmingEventMatcher
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FlareInspectionAlarmingEventServiceTest {
    private val eventProcessor = mockk<EventProcessor<FlareInspectionEventData>>(relaxUnitFun = true)
    private val alarmEndedProcessor = mockk<EventProcessor<AlarmingEventData.Ended>>(relaxUnitFun = true)
    private val tested = FlareInspectionAlarmingEventService(
        eventProcessors = listOf(eventProcessor),
        alarmEndedProcessors = listOf(alarmEndedProcessor)
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should not generate event if event frames are cleared mid processing`() {
        // Given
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
                        fire = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED),
                        smoke = FlareInspectionFireSmokeValue(TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                    )
                )
            )
        }

        // When
        telemetries.forEachIndexed { index, flareInspectionTelemetry ->
            if (index == (analyticsEventingSettingsDTO.delayTimeSeconds / 2)) {
                tested.disableAlarmingForStream(streamId)
            }
            tested.coordinateEvents(flareInspectionTelemetry, analyticsEventingSettingsDTO)
        }

        // Then
        verify { eventProcessor wasNot called }
    }

    @ParameterizedTest
    @MethodSource("flareInspectionTestSource")
    fun `should generate proper alarming events for test case`(testInput: FlareInspectionAlarmingTestInput) {
        // When
        testInput.telemetries.forEach { tested.coordinateEvents(it, testInput.eventingSettings) }

        // Then
        testInput.expectedSentFlareInspectionAlarmEvents.forEach {
            verify(exactly = 1) { eventProcessor.processEvent(alarmingEventMatcher(it)) }
        }
        confirmVerified(eventProcessor)
    }

    @Test
    fun `should dispatch alarm ended events for all previously dispatched alarms now being ended by no detection`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        val zones = List(50) { UUID.randomUUID().toString() }.associateWith { randomZoneDetections() }
        val numberOfExpectedEvents = zones.values.countTotalAlarmingStates()
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithAlarmingState = List(eventingSettings.delayTimeSeconds + 1) {
            createTelemetryWithFixedZones(
                streamId = streamId,
                zones = zones,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutAlarmingState = createFlareInspectionTelemetry(
            streamId = streamId,
            timestamp = telemetriesWithAlarmingState.last().timestamp + 1.seconds,
            zones = zones.keys.map {
                FlareInspectionSimpleZone(
                    zoneId = it,
                    fire = FlareInspectionFireSmokeValue(status = TelemetryFlareInspectionFireSmokeStatus.DETECTED),
                    smoke = FlareInspectionFireSmokeValue(status = TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
                )
            }
        )
        val dispatchedEvents = mutableListOf<FlareInspectionEventData>()
        justRun { eventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithAlarmingState.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }
        val expectedAlarmEndedEvents = dispatchedEvents.map {
            AlarmingEventData.Ended(
                alarmId = it.alarmId,
                streamId = streamId,
                endTimestamp = telemetryWithoutAlarmingState.timestamp
            )
        }

        // When
        tested.coordinateEvents(telemetryWithoutAlarmingState, eventingSettings)

        // Then
        assertThat(expectedAlarmEndedEvents).hasSize(numberOfExpectedEvents)
        expectedAlarmEndedEvents.forEach {
            verify { alarmEndedProcessor.processEvent(alarmingEventMatcher(it, ignoreAlarmId = false)) }
        }
        confirmVerified(alarmEndedProcessor)
    }

    @Test
    fun `should dispatch alarm ended events for all previously dispatched alarms now being ended by no zones in telemetry`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        val zones = List(50) { UUID.randomUUID().toString() }.associateWith { randomZoneDetections() }
        val numberOfExpectedEvents = zones.values.countTotalAlarmingStates()
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithAlarmingState = List(eventingSettings.delayTimeSeconds + 1) {
            createTelemetryWithFixedZones(
                streamId = streamId,
                zones = zones,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutAlarmingState = createFlareInspectionTelemetry(
            streamId = streamId,
            timestamp = telemetriesWithAlarmingState.last().timestamp + 1.seconds,
            zones = emptyList()
        )
        val dispatchedEvents = mutableListOf<FlareInspectionEventData>()
        justRun { eventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithAlarmingState.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }
        val expectedAlarmEndedEvents = dispatchedEvents.map {
            AlarmingEventData.Ended(
                alarmId = it.alarmId,
                streamId = streamId,
                endTimestamp = telemetryWithoutAlarmingState.timestamp
            )
        }

        // When
        tested.coordinateEvents(telemetryWithoutAlarmingState, eventingSettings)

        // Then
        assertThat(expectedAlarmEndedEvents).hasSize(numberOfExpectedEvents)
        expectedAlarmEndedEvents.forEach {
            verify { alarmEndedProcessor.processEvent(alarmingEventMatcher(it, ignoreAlarmId = false)) }
        }
        confirmVerified(alarmEndedProcessor)
    }

    @Test
    fun `should not dispatch alarm ended event for alarm which has not yet been dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        val zones = List(50) { UUID.randomUUID().toString() }.associateWith { randomZoneDetections() }
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithAlarmingState = List(eventingSettings.delayTimeSeconds) {
            createTelemetryWithFixedZones(
                streamId = streamId,
                zones = zones,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutAlarmingState = createFlareInspectionTelemetry(
            streamId = streamId,
            timestamp = telemetriesWithAlarmingState.last().timestamp + 1.seconds,
            zones = emptyList()
        )

        telemetriesWithAlarmingState.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }

        // When
        tested.coordinateEvents(telemetryWithoutAlarmingState, eventingSettings)

        // Then
        verify {
            listOf(eventProcessor, alarmEndedProcessor) wasNot called
        }
    }

    private fun createTelemetryWithFixedZones(
        streamId: String,
        zones: Map<String, ZoneDetections>,
        timestamp: OffsetDateTime
    ) = createFlareInspectionTelemetry(
        streamId = streamId,
        timestamp = timestamp,
        zones = zones.map { (id, detections) ->
            FlareInspectionSimpleZone(
                zoneId = id,
                fire = FlareInspectionFireSmokeValue(
                    status = detections.fire,
                    confidence = Random.nextFloat()
                ),
                smoke = FlareInspectionFireSmokeValue(
                    status = detections.smoke,
                    confidence = Random.nextFloat()
                )
            )
        }
    )

    private fun randomZoneDetections() = ZoneDetections(
        fire = TelemetryFlareInspectionFireSmokeStatus.entries.random(),
        smoke = TelemetryFlareInspectionFireSmokeStatus.entries.random()
    )

    private fun Iterable<ZoneDetections>.countTotalAlarmingStates() = sumOf {
        var count = 0
        if (it.fire == TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED) count++
        if (it.smoke == TelemetryFlareInspectionFireSmokeStatus.DETECTED) count++
        count
    }

    private data class ZoneDetections(
        val fire: TelemetryFlareInspectionFireSmokeStatus,
        val smoke: TelemetryFlareInspectionFireSmokeStatus
    )

    private fun flareInspectionTestSource() = FlareInspectionAlarmingTestSources.flareInspectionAlarmingSources()
}
