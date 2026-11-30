package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionItem
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.utils.alarmingEventMatcher
import io.mockk.MockKVerificationScope
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@TestInstance(Lifecycle.PER_CLASS)
class FallDetectionAlarmingEventServiceTest {
    private val mockedEventProcessor = mockk<EventProcessor<FallDetectionEventData>>(relaxUnitFun = true)
    private val mockedAlarmEndedProcessor = mockk<EventProcessor<AlarmingEventData.Ended>>(relaxed = true)

    private val tested = FallDetectionAlarmingEventService(
        eventProcessors = listOf(mockedEventProcessor),
        alarmEndedProcessors = listOf(mockedAlarmEndedProcessor)
    )

    @BeforeEach
    fun setUp() {
        clearAllMocks()
    }

    @Test
    fun `should dispatch events with correct data when fall is detected and dead-time finished`() {
        // Given
        val deadTimeSeconds = 5
        val cooldownSeconds = 2
        val mockedStreamId = "mockedStreamId1"
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = deadTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val telemetriesWithResults = createSampleTelemetries(
            numberOfTelemetries = deadTimeSeconds + 1,
            streamId = mockedStreamId
        ).map { it to detectedSmoothingResult(it) }

        // When
        telemetriesWithResults.forEach { (telemetry, smoothingResult) ->
            tested.coordinateEvents(
                telemetry = telemetry,
                smoothingResult = smoothingResult,
                eventingSettings = eventingSettings
            )
        }

        // Then
        verify(exactly = 1) {
            mockedEventProcessor.processEvent(
                fallDetectionEventDataMatcher(telemetry = telemetriesWithResults.last().first)
            )
        }
    }

    @Test
    fun `should not dispatch new events when last event cooldown is not finished`() {
        // Given
        val deadTimeSeconds = 5
        val cooldownSeconds = 3
        val mockedStreamId = "mockedStreamId2"
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = deadTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )

        val telemetriesWithResults = createSampleTelemetries(
            numberOfTelemetries = deadTimeSeconds + cooldownSeconds,
            streamId = mockedStreamId
        ).map { it to detectedSmoothingResult(it) }

        // When
        telemetriesWithResults.forEach { (telemetry, smoothingResult) ->
            tested.coordinateEvents(
                telemetry = telemetry,
                smoothingResult = smoothingResult,
                eventingSettings = eventingSettings
            )
        }

        // Then
        verify(exactly = 1) {
            mockedEventProcessor.processEvent(any())
        }
    }

    @Test
    fun `should not dispatch any events when still in deadTime`() {
        // Given
        val deadTimeSeconds = 8
        val cooldownSeconds = 3
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = deadTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val mockedStreamId = "mockedStreamId3"
        val telemetriesWithResults = createSampleTelemetries(
            numberOfTelemetries = deadTimeSeconds,
            streamId = mockedStreamId
        ).map { it to detectedSmoothingResult(it) }

        // When
        telemetriesWithResults.forEach { (telemetry, smoothingResult) ->
            tested.coordinateEvents(
                telemetry = telemetry,
                smoothingResult = smoothingResult,
                eventingSettings = eventingSettings
            )
        }

        // Then
        verify { mockedEventProcessor wasNot called }
    }

    @Test
    fun `should cancel currently processed events dispatch when newest smoothing result reports fall not detected`() {
        // When
        val deadTimeSeconds = 8
        val cooldownSeconds = 3
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = deadTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val mockedStreamId = "mockedStreamId4"
        val firstTelemetriesBatchWithResults = createSampleTelemetries(
            numberOfTelemetries = deadTimeSeconds,
            streamId = mockedStreamId
        ).map { it to detectedSmoothingResult(it) }

        val telemetryWithNotDetectedResult = createSingleTelemetry(
            streamId = mockedStreamId,
            timestamp = firstTelemetriesBatchWithResults.last().first.timestamp.plusSeconds(1)
        ).let { it to notDetectedSmoothingResult(it) }

        // When
        (firstTelemetriesBatchWithResults + telemetryWithNotDetectedResult)
            .forEach { (telemetry, smoothingResult) ->
                tested.coordinateEvents(
                    telemetry = telemetry,
                    smoothingResult = smoothingResult,
                    eventingSettings = eventingSettings
                )
            }

        verify { mockedEventProcessor wasNot called }
    }

    @Test
    fun `should properly dispatch alarm ended event when previously dispatched alarming alarm is ended`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val deadTimeSeconds = Random.nextInt(5, 10)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = deadTimeSeconds)
        val allTelemetries = createSampleTelemetries(deadTimeSeconds + 3, streamId)

        val dispatchedEventSlot = slot<FallDetectionEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEventSlot)) }

        allTelemetries.dropLast(1).forEach {
            tested.coordinateEvents(
                telemetry = it,
                smoothingResult = detectedSmoothingResult(it),
                eventingSettings = eventingSettings
            )
        }
        val expectedEndedEventData = AlarmingEventData.Ended(
            alarmId = dispatchedEventSlot.captured.alarmId,
            streamId = streamId,
            endTimestamp = allTelemetries.last().timestamp
        )

        // When
        tested.coordinateEvents(
            telemetry = allTelemetries.last(),
            smoothingResult = notDetectedSmoothingResult(allTelemetries.last()),
            eventingSettings = eventingSettings
        )

        // Then
        verify {
            mockedAlarmEndedProcessor.processEvent(
                alarmingEventMatcher(expectedEndedEventData, ignoreAlarmId = false)
            )
        }
    }

    @Test
    fun `should not dispatch alarm ended event for alarm which has not yet been dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val deadTimeSeconds = Random.nextInt(5, 10)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = deadTimeSeconds)
        val allTelemetries = createSampleTelemetries(deadTimeSeconds + 1, streamId)

        val dispatchedEventSlot = slot<FallDetectionEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEventSlot)) }

        allTelemetries.dropLast(1).forEach {
            tested.coordinateEvents(
                telemetry = it,
                smoothingResult = detectedSmoothingResult(it),
                eventingSettings = eventingSettings
            )
        }

        // When
        tested.coordinateEvents(
            telemetry = allTelemetries.last(),
            smoothingResult = notDetectedSmoothingResult(allTelemetries.last()),
            eventingSettings = eventingSettings
        )

        // Then
        verify {
            listOf(mockedEventProcessor, mockedAlarmEndedProcessor) wasNot called
        }
    }

    private fun detectedSmoothingResult(telemetry: FallDetectionTelemetry) = FallDetectionSmoothingResult(
        currentFallConfidence = 1.0f,
        telemetryTimestamp = telemetry.timestamp,
        detectionThreshold = 0.5f
    )

    private fun notDetectedSmoothingResult(telemetry: FallDetectionTelemetry) = FallDetectionSmoothingResult(
        currentFallConfidence = 0.3f,
        telemetryTimestamp = telemetry.timestamp,
        detectionThreshold = 0.5f
    )

    private fun MockKVerificationScope.fallDetectionEventDataMatcher(
        telemetry: FallDetectionTelemetry
    ): FallDetectionEventData = match { arg ->
        arg.streamId == telemetry.streamId && arg.telemetry == telemetry
    }

    private fun createSampleTelemetries(
        numberOfTelemetries: Int,
        streamId: String
    ) = List(numberOfTelemetries) {
        createSingleTelemetry(
            streamId = streamId,
            timestamp = OffsetDateTime.now() + it.seconds
        )
    }

    private fun createSingleTelemetry(
        streamId: String,
        timestamp: OffsetDateTime
    ) = FallDetectionTelemetry(
        streamId = streamId,
        detectedPeople = listOf(
            FallDetectionItem(
                fallConfidence = Random.nextFloat(),
                bbox = createRandomBoundingBox()
            )
        ),
        timestamp = timestamp
    )
}
