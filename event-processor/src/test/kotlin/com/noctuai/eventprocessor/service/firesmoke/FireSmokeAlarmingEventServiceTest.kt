package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.collection.createFireSmokeTelemetry
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.AlarmingEventData.Ended
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.utils.alarmingEventMatcher
import io.mockk.MockKVerificationScope
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyAll
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

internal class FireSmokeAlarmingEventServiceTest {
    private val eventProcessor: EventProcessor<FireSmokeEventData> = mockk(relaxUnitFun = true)
    private val alarmEndedEventProcessor: EventProcessor<AlarmingEventData.Ended> = mockk(relaxUnitFun = true)
    private val tested = FireSmokeAlarmingEventService(
        eventProcessors = listOf(eventProcessor),
        alarmEndedProcessors = listOf(alarmEndedEventProcessor)
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should not generate event if nothing happens`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(3, 5)
        val streamId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(testEventingSettings.delayTimeSeconds * 2) {
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + it.seconds
            )
        }

        // When
        telemetries.forEach { tested.coordinateEvents(it, testEventingSettings) }
        // Then
        verify { eventProcessor wasNot called }
    }

    @Test
    fun `should not generate event if eventing is disabled`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(3, 2)
        val streamId = UUID.randomUUID().toString()
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = List(testEventingSettings.delayTimeSeconds + 1) {
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + it.seconds
            )
        }

        // When
        telemetries.dropLast(1).forEach { tested.coordinateEvents(it, testEventingSettings) }
        tested.disableAlarmingForStream(streamId)
        tested.coordinateEvents(telemetries.last(), testEventingSettings)

        // Then
        verify(exactly = 0) { eventProcessor.processEvent(any()) }
    }

    @Test
    fun `should generate one event for fire with correct payload`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(3, 5)
        val streamId = UUID.randomUUID().toString()
        val fireDetections = buildList {
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(5) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(2) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
        }
        val expectedTelemetryWithAlarmIndex =
            fireDetections.indexOf(TelemetryFireSmokeStatus.DETECTED) + testEventingSettings.delayTimeSeconds
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = fireDetections.mapIndexed { index, fireStatus ->
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = fireStatus,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + index.seconds
            )
        }

        // When
        telemetries.forEach { tested.coordinateEvents(it, testEventingSettings) }

        // Then
        verify(exactly = 1) {
            eventProcessor.processEvent(
                fireSmokeEventDataMatcher(telemetries[expectedTelemetryWithAlarmIndex], FireSmokeEventType.FIRE)
            )
        }
    }

    @Test
    fun `should not generate event for short telemetry`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(3, 5)
        val streamId = UUID.randomUUID().toString()
        val fireDetections = buildList {
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(2) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
        }
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = fireDetections.mapIndexed { index, fireStatus ->
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = fireStatus,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + index.seconds
            )
        }

        // When
        telemetries.forEach { tested.coordinateEvents(it, testEventingSettings) }

        // Then
        verify { eventProcessor wasNot called }
    }

    @Test
    fun `should generate multiple events for long lasting telemetry with long cooldown`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(3, 5)
        val streamId = UUID.randomUUID().toString()
        val fireDetections = buildList {
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(9) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(5) { add(TelemetryFireSmokeStatus.DETECTED) }
        }
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = fireDetections.mapIndexed { index, fireStatus ->
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = fireStatus,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + index.seconds

            )
        }

        // When
        telemetries.forEach { tested.coordinateEvents(it, testEventingSettings) }

        // Then
        verify(exactly = 3) {
            eventProcessor.processEvent(match { it.eventType == FireSmokeEventType.FIRE })
        }
    }

    @Test
    fun `should generate multiple events for long lasting telemetry with short cooldown`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(2, 3)
        val streamId = UUID.randomUUID().toString()
        val fireDetections = buildList {
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(12) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
        }
        val initialTimestamp = OffsetDateTime.now()
        val telemetries = fireDetections.mapIndexed { index, fireStatus ->
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = fireStatus,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + index.seconds
            )
        }

        // When
        telemetries.forEach { tested.coordinateEvents(it, testEventingSettings) }

        // Then
        verify(exactly = 4) {
            eventProcessor.processEvent(match { it.eventType == FireSmokeEventType.FIRE })
        }
    }

    @Test
    fun `should generate events with correct payloads for same analytics with different event types`() {
        // Given
        val testEventingSettings = createSampleEventingSettingsDTO(2, 5)
        val streamId = UUID.randomUUID().toString()
        val fireDetections = buildList {
            repeat(3) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
            repeat(5) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(2) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
        }

        val smokeDetections = buildList {
            add(TelemetryFireSmokeStatus.NOT_DETECTED)
            repeat(5) { add(TelemetryFireSmokeStatus.DETECTED) }
            repeat(4) { add(TelemetryFireSmokeStatus.NOT_DETECTED) }
        }

        val initialTimestamp = OffsetDateTime.now()
        val telemetries = fireDetections.zip(smokeDetections).mapIndexed { index, (fireStatus, smokeStatus) ->
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = fireStatus,
                smokeStatus = smokeStatus,
                timestamp = initialTimestamp + index.seconds

            )
        }

        // When
        telemetries.forEach {
            tested.coordinateEvents(it, testEventingSettings)
        }

        // Then
        verifyAll {
            eventProcessor.processEvent(fireSmokeEventDataMatcher(telemetries[5], FireSmokeEventType.FIRE))
            eventProcessor.processEvent(fireSmokeEventDataMatcher(telemetries[3], FireSmokeEventType.SMOKE))
        }
    }

    @Test
    fun `should properly dispatch alarm ended event when previously dispatched fire alarm is ended`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = 6
        )
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithFireDetection = List(eventingSettings.delayTimeSeconds + 1) {
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = analyticsType,
                fireStatus = TelemetryFireSmokeStatus.DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutDetection = createFireSmokeTelemetry(
            streamId = streamId,
            analyticsType = analyticsType,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
            timestamp = telemetriesWithFireDetection.last().timestamp + 1.seconds
        )
        val dispatchedEvents = mutableListOf<FireSmokeEventData>()
        justRun { eventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithFireDetection.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }
        val dispatchedFireAlarm = dispatchedEvents.first { it.eventType == FireSmokeEventType.FIRE }
        val expectedEndedAlarmData = AlarmingEventData.Ended(
            alarmId = dispatchedFireAlarm.alarmId,
            streamId = streamId,
            endTimestamp = telemetryWithoutDetection.timestamp
        )

        // When
        tested.coordinateEvents(telemetryWithoutDetection, eventingSettings)

        // Then
        verify {
            alarmEndedEventProcessor.processEvent(
                alarmingEventMatcher(expectedEvent = expectedEndedAlarmData, ignoreAlarmId = false)
            )
        }
    }

    @Test
    fun `should dispatch alarm ended events for both fire and smoke alarms previously dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsType = FireSmokeAnalyticsType.entries.random()
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = 6
        )
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithFireDetection = List(eventingSettings.delayTimeSeconds + 1) {
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = analyticsType,
                fireStatus = TelemetryFireSmokeStatus.DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutDetection = createFireSmokeTelemetry(
            streamId = streamId,
            analyticsType = analyticsType,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            timestamp = telemetriesWithFireDetection.last().timestamp + 1.seconds
        )
        val dispatchedEvents = mutableListOf<FireSmokeEventData>()
        justRun { eventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithFireDetection.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }
        val expectedEndedAlarmsData = dispatchedEvents.map {
            AlarmingEventData.Ended(
                alarmId = it.alarmId,
                streamId = streamId,
                endTimestamp = telemetryWithoutDetection.timestamp
            )
        }
        // When
        tested.coordinateEvents(telemetryWithoutDetection, eventingSettings)

        // Then
        assertThat(expectedEndedAlarmsData).hasSize(2)
        verify {
            expectedEndedAlarmsData.forEach {
                alarmEndedEventProcessor.processEvent(
                    alarmingEventMatcher(expectedEvent = it, ignoreAlarmId = false)
                )
            }
        }
    }

    @Test
    fun `should not dispatch alarm ended event for alarm which has not yet been dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsType = FireSmokeAnalyticsType.entries.random()
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = 6
        )
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithFireDetection = List(eventingSettings.delayTimeSeconds) {
            createFireSmokeTelemetry(
                streamId = streamId,
                analyticsType = analyticsType,
                fireStatus = TelemetryFireSmokeStatus.DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutDetection = createFireSmokeTelemetry(
            streamId = streamId,
            analyticsType = analyticsType,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            timestamp = telemetriesWithFireDetection.last().timestamp + 1.seconds
        )
        telemetriesWithFireDetection.forEach {
            tested.coordinateEvents(it, eventingSettings)
        }

        // When
        tested.coordinateEvents(telemetryWithoutDetection, eventingSettings)

        // Then
        verify {
            listOf(eventProcessor, alarmEndedEventProcessor) wasNot called
        }
    }

    private fun MockKVerificationScope.fireSmokeEventDataMatcher(
        telemetry: FireSmokeTelemetry,
        eventType: FireSmokeEventType
    ): FireSmokeEventData = match { arg ->
        arg.streamId == telemetry.streamId && arg.telemetry == telemetry && arg.eventType == eventType
    }
}
