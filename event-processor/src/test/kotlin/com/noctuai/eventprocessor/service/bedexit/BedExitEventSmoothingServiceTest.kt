package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.commons.dto.event.BedExitEventSettingsDTO
import com.noctuai.eventprocessor.model.bedexit.BedExitEventData
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitAlarmingEventSmoothingService
import com.noctuai.persistence.generators.TelemetryProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID

class BedExitEventSmoothingServiceTest {
    private val bedExitEventSettingsCache: BedExitEventSettingsCache = mockk()
    private val eventProcessor: EventProcessor<BedExitEventData> = mockk(relaxed = true)
    private val tested = BedExitAlarmingEventSmoothingService(
        bedExitEventSettingsCache = bedExitEventSettingsCache,
        eventProcessors = listOf(eventProcessor)
    )

    @Test
    fun `should not send event on insufficient telemetry count`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 5,
            minBedExitSeconds = 5
        )
        val expectedTelemetryState = TelemetryBedsState(5, 5)

        // When
        simulateSendingTelemetries(
            streamId,
            listOf(1 to expectedTelemetryState)
        )

        // Then
        verify(exactly = 0) {
            eventProcessor.processEvent(match { it.telemetry.bedsState == expectedTelemetryState })
        }
    }

    @Test
    fun `should send event on 15th telemetry received`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 5,
            minBedExitSeconds = 5
        )
        val expectedTelemetryState = TelemetryBedsState(5, 5)

        // When
        simulateSendingTelemetries(
            streamId,
            listOf(
                10 to TelemetryBedsState(5, 5),
                10 to TelemetryBedsState(7, 3),
                8 to TelemetryBedsState(4, 6),
                2 to expectedTelemetryState
            )
        )

        // Then
        verify(exactly = 1) {
            eventProcessor.processEvent(match { it.telemetry.bedsState == expectedTelemetryState })
        }
    }

    @Test
    fun `should send events after 15th telemetry for increasing beds count`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 5,
            minBedExitSeconds = 5
        )

        // When
        simulateSendingTelemetries(
            streamId,
            listOf(
                10 to TelemetryBedsState(5, 5),
                10 to TelemetryBedsState(7, 3),
                10 to TelemetryBedsState(4, 6),
                8 to TelemetryBedsState(6, 5),
                2 to TelemetryBedsState(10, 10)
            )
        )

        // Then
        verify(exactly = 1) {
            eventProcessor.processEvent(
                match {
                    it.telemetry.bedsState == TelemetryBedsState(
                        occupiedBedsCount = 5,
                        unoccupiedBedsCount = 5
                    )
                }
            )
        }
        verify(exactly = 1) {
            eventProcessor.processEvent(
                match {
                    it.telemetry.bedsState == TelemetryBedsState(
                        occupiedBedsCount = 6,
                        unoccupiedBedsCount = 5
                    )
                }
            )
        }
    }

    @Test
    fun `should send not more than 1 event for many telemetries without increasing bed count`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 5,
            minBedExitSeconds = 5
        )
        val expectedTelemetryState = TelemetryBedsState(5, 5)

        // When
        simulateSendingTelemetries(
            streamId,
            listOf(
                20 to expectedTelemetryState,
                10 to TelemetryBedsState(4, 5),
                50 to TelemetryBedsState(3, 5)
            )
        )

        // Then
        verify(exactly = 1) {
            eventProcessor.processEvent(match { it.telemetry.bedsState == expectedTelemetryState })
        }
    }

    @Test
    fun `should correctly send 2 events for shorter timers and 1 for longer for different streams`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val streamId2 = UUID.randomUUID().toString()
        val expectedFirstStreamState = TelemetryBedsState(5, 5)
        val expectedSecondStreamState = TelemetryBedsState(12, 5)
        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 5,
            minBedExitSeconds = 5
        )

        every { bedExitEventSettingsCache.getBedExitSettings(streamId = streamId2) } returns BedExitEventSettingsDTO(
            minBedEnterSeconds = 2,
            minBedExitSeconds = 5
        )
        // When
        simulateSendingTelemetries(
            streamId,
            listOf(
                20 to TelemetryBedsState(5, 5)
            )
        )
        simulateSendingTelemetries(
            streamId2,
            listOf(
                11 to TelemetryBedsState(5, 5),
                4 to expectedSecondStreamState
            )
        )
        simulateSendingTelemetries(
            streamId,
            listOf(
                10 to expectedFirstStreamState
            )
        )

        // Then
        verify(exactly = 1) {
            eventProcessor.processEvent(
                match {
                    it.streamId == streamId2 && it.telemetry.bedsState == TelemetryBedsState(
                        occupiedBedsCount = 6,
                        unoccupiedBedsCount = 5
                    )
                }
            )
        }
        verify(exactly = 1) {
            eventProcessor.processEvent(
                match {
                    it.streamId == streamId2 && it.telemetry.bedsState == TelemetryBedsState(
                        occupiedBedsCount = 7,
                        unoccupiedBedsCount = 5
                    )
                }
            )
        }
        verify(exactly = 1) {
            eventProcessor.processEvent(
                match {
                    it.streamId == streamId && it.telemetry.bedsState == expectedFirstStreamState
                }
            )
        }
    }

    private fun simulateSendingTelemetries(
        streamId: String,
        telemetriesCountsForStates: List<Pair<Int, TelemetryBedsState>>
    ) {
        telemetriesCountsForStates.forEach { countForState ->
            repeat(countForState.first) {
                tested.coordinateBedExitEvents(
                    BedExitTelemetry(
                        streamId = streamId,
                        bedsState = countForState.second,
                        telemetryData = TelemetryProvider.generateTelemetryDTO(
                            streamId = streamId,
                            timestamp = OffsetDateTime.now().plusMinutes(20)
                        )
                    )
                )
            }
        }
    }
}
