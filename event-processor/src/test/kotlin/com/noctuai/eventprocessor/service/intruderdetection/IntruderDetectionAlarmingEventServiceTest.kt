package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.eventprocessor.collection.createIntruderDetectionTelemetryInputs
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.AlarmingEventData.Ended
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.sources.IntruderDetectionAlarmingTestInput
import com.noctuai.eventprocessor.sources.IntruderDetectionAlarmingTestSources
import com.noctuai.eventprocessor.utils.alarmingEventMatcher
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.util.UUID

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IntruderDetectionAlarmingEventServiceTest {
    private val mockedEventProcessor = mockk<EventProcessor<IntruderDetectionEventData>>(relaxUnitFun = true)
    private val mockedAlarmEndedProcessor = mockk<EventProcessor<AlarmingEventData.Ended>>(relaxUnitFun = true)
    private val tested = IntruderDetectionAlarmingEventService(
        eventProcessors = listOf(mockedEventProcessor),
        alarmEndedProcessors = listOf(mockedAlarmEndedProcessor)
    )

    @BeforeEach
    fun setUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("source")
    fun `should process incoming telemetries and properly delegate event processing to event processor`(
        testInput: IntruderDetectionAlarmingTestInput
    ) {
        // Given
        val dispatchedEventsSlot = mutableListOf<IntruderDetectionEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEventsSlot)) }

        // When
        testInput.incomingTelemetries.forEach {
            tested.processTelemetry(it.telemetry, it.smoothingResult, testInput.eventingSettings)
        }

        // Then
        testInput.dispatchedEventsExpectation(dispatchedEventsSlot)
    }

    @Test
    fun `should properly dispatch alarm ended event when previously dispatched alarming alarm is ended`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 3)
        val totalTelemetriesCount = eventingSettings.delayTimeSeconds + 2
        val detectionThreshold = randomFloat(0.1f, 0.9f)
        val allInputs = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { index -> index != totalTelemetriesCount - 1 }
        )
        val inputsWithDetection = allInputs.dropLast(1)
        val inputWithoutDetection = allInputs.last()
        val dispatchedAlarmSlot = slot<IntruderDetectionEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedAlarmSlot)) }

        inputsWithDetection.forEach {
            tested.processTelemetry(
                telemetry = it.telemetry,
                smoothingResult = it.smoothingResult,
                eventingSettings = eventingSettings
            )
        }
        val expectedAlarmEndedEventData = AlarmingEventData.Ended(
            alarmId = dispatchedAlarmSlot.captured.alarmId,
            streamId = streamId,
            endTimestamp = allInputs.last().telemetry.timestamp
        )

        // When
        tested.processTelemetry(
            telemetry = inputWithoutDetection.telemetry,
            smoothingResult = inputWithoutDetection.smoothingResult,
            eventingSettings = eventingSettings
        )

        // Then
        verify {
            mockedAlarmEndedProcessor.processEvent(
                alarmingEventMatcher(expectedEvent = expectedAlarmEndedEventData, ignoreAlarmId = false)
            )
        }
    }

    @Test
    fun `should not dispatch alarm ended event for alarm which has not yet been dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 3)
        val totalTelemetriesCount = eventingSettings.delayTimeSeconds + 1
        val detectionThreshold = randomFloat(0.1f, 0.9f)
        val allInputs = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { index -> index != totalTelemetriesCount - 1 }
        )
        val inputsWithDetection = allInputs.dropLast(1)
        val inputWithoutDetection = allInputs.last()

        inputsWithDetection.forEach {
            tested.processTelemetry(
                telemetry = it.telemetry,
                smoothingResult = it.smoothingResult,
                eventingSettings = eventingSettings
            )
        }

        // When
        tested.processTelemetry(
            telemetry = inputWithoutDetection.telemetry,
            smoothingResult = inputWithoutDetection.smoothingResult,
            eventingSettings = eventingSettings
        )

        // Then
        verify {
            mockedEventProcessor wasNot called
            mockedAlarmEndedProcessor wasNot called
        }
    }

    private fun source() = IntruderDetectionAlarmingTestSources.source()
}
