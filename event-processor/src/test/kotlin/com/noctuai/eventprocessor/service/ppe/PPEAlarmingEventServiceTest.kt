package com.noctuai.eventprocessor.service.ppe

import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.collection.createRandomPPEPersonTelemetry
import com.noctuai.eventprocessor.collection.createTestPPEDetectionSettings
import com.noctuai.eventprocessor.model.AlarmingEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.PPEEventServiceTestSources
import com.noctuai.eventprocessor.sources.PPEEventTestInput
import com.noctuai.eventprocessor.utils.alarmingEventMatcher
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@TestInstance(Lifecycle.PER_CLASS)
class PPEAlarmingEventServiceTest {
    private val analyticsDetectionSettingsCacheService = mockk<AnalyticsDetectionSettingsCacheService>()
    private val mockedEventProcessor = mockk<EventProcessor<PPEEventData>>(relaxUnitFun = true)
    private val mockedAlarmEndedProcessor = mockk<EventProcessor<AlarmingEventData.Ended>>(relaxUnitFun = true)
    private val tested = PPEAlarmingEventService(
        eventProcessors = listOf(mockedEventProcessor),
        alarmEndedProcessors = listOf(mockedAlarmEndedProcessor),
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("singlePersonSingleStreamSource")
    fun `should process incoming telemetries and properly delegate event processing to event processor`(
        testInput: PPEEventTestInput
    ) {
        // Given
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(any(), AnalyticsType.PPE)
        } returns testInput.analyticsDetectionSettings

        val dispatchedEvents = mutableListOf<PPEEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEvents)) }

        // When
        testInput.incomingTelemetries.forEach {
            tested.processPPETelemetry(it, testInput.eventingSettings)
        }

        // Then
        assertThat(dispatchedEvents)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(PPEEventData::id.name, PPEEventData::alarmId.name)
            .isEqualTo(testInput.expectedProcessedEvents)
    }

    @ParameterizedTest
    @MethodSource("singlePersonSingleStreamSource")
    fun `should process incoming telemetries and delegate event processing to event processor only for tracked items`(
        testInput: PPEEventTestInput
    ) {
        // Given
        val trackedItem = PPETrackedItem.VEST
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(any(), AnalyticsType.PPE)
        } returns testInput.analyticsDetectionSettings andThen testInput.analyticsDetectionSettings.copy(
            trackedItems = enumSetOf(trackedItem)
        )
        val expectedEventsForTrackedItems =
            testInput.expectedProcessedEvents.filter { it.missingItemType == trackedItem }
        val dispatchedEvents = mutableListOf<PPEEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEvents)) }

        // When
        testInput.incomingTelemetries.forEach {
            tested.processPPETelemetry(it, testInput.eventingSettings)
        }

        // Then
        assertThat(dispatchedEvents)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(PPEEventData::id.name, PPEEventData::alarmId.name)
            .isEqualTo(expectedEventsForTrackedItems)
    }

    @Test
    fun `should dispatch alarm ended events for all previously dispatched alarms now being ended by no detection`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val detectionSettings = createTestPPEDetectionSettings()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(streamId, AnalyticsType.PPE)
        } returns detectionSettings

        val people = List(50) { Random.nextLong(100_000) }.associateWith { randomPersonDetections() }
        val numberOfExpectedEvents = people.values.countTotalMissingItems()
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithDetections = List(eventingSettings.delayTimeSeconds + 1) {
            createTelemetryWithFixedPeople(
                streamId = streamId,
                people = people,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithoutAnyDetections = PPETelemetry(
            streamId = streamId,
            people = people.keys.map {
                createRandomPPEPersonTelemetry(
                    personId = it,
                    hardHatStatus = TelemetryPPEStatus.DETECTED,
                    vestStatus = TelemetryPPEStatus.DETECTED
                )
            },
            timestamp = telemetriesWithDetections.last().timestamp + 1.seconds
        )
        val dispatchedEvents = mutableListOf<PPEEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithDetections.forEach {
            tested.processPPETelemetry(it, eventingSettings)
        }
        val expectedAlarmEndedEvents = dispatchedEvents.map {
            AlarmingEventData.Ended(
                alarmId = it.alarmId,
                streamId = streamId,
                endTimestamp = telemetryWithoutAnyDetections.timestamp
            )
        }

        // When
        tested.processPPETelemetry(telemetryWithoutAnyDetections, eventingSettings)

        // Then
        assertThat(expectedAlarmEndedEvents).hasSize(numberOfExpectedEvents)
        expectedAlarmEndedEvents.forEach {
            verify { mockedAlarmEndedProcessor.processEvent(alarmingEventMatcher(it, ignoreAlarmId = false)) }
        }
        confirmVerified(mockedAlarmEndedProcessor)
    }

    @Test
    fun `should dispatch alarm ended events for all previously dispatched alarms now being ended by no people in telemetry`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val detectionSettings = createTestPPEDetectionSettings()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(streamId, AnalyticsType.PPE)
        } returns detectionSettings

        val people = List(50) { Random.nextLong(100_000) }.associateWith { randomPersonDetections() }
        val numberOfExpectedEvents = people.values.countTotalMissingItems()
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithDetections = List(eventingSettings.delayTimeSeconds + 1) {
            createTelemetryWithFixedPeople(
                streamId = streamId,
                people = people,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithNoPeople = PPETelemetry(
            streamId = streamId,
            people = emptyList(),
            timestamp = telemetriesWithDetections.last().timestamp + 1.seconds
        )
        val dispatchedEvents = mutableListOf<PPEEventData>()
        justRun { mockedEventProcessor.processEvent(capture(dispatchedEvents)) }

        telemetriesWithDetections.forEach {
            tested.processPPETelemetry(it, eventingSettings)
        }
        val expectedAlarmEndedEvents = dispatchedEvents.map {
            AlarmingEventData.Ended(
                alarmId = it.alarmId,
                streamId = streamId,
                endTimestamp = telemetryWithNoPeople.timestamp
            )
        }

        // When
        tested.processPPETelemetry(telemetryWithNoPeople, eventingSettings)

        // Then
        assertThat(expectedAlarmEndedEvents).hasSize(numberOfExpectedEvents)
        expectedAlarmEndedEvents.forEach {
            verify {
                mockedAlarmEndedProcessor.processEvent(alarmingEventMatcher(it, ignoreAlarmId = false))
            }
        }
        confirmVerified(mockedAlarmEndedProcessor)
    }

    @Test
    fun `should not dispatch alarm ended event for alarm which has not yet been dispatched`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val detectionSettings = createTestPPEDetectionSettings()
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = Random.nextInt(5, 10))
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(streamId, AnalyticsType.PPE)
        } returns detectionSettings

        val people = List(50) { Random.nextLong(100_000) }.associateWith { randomPersonDetections() }
        val initialTimestamp = OffsetDateTime.now()
        val telemetriesWithDetections = List(eventingSettings.delayTimeSeconds) {
            createTelemetryWithFixedPeople(
                streamId = streamId,
                people = people,
                timestamp = initialTimestamp + it.seconds
            )
        }
        val telemetryWithNoPeople = PPETelemetry(
            streamId = streamId,
            people = emptyList(),
            timestamp = telemetriesWithDetections.last().timestamp + 1.seconds
        )

        telemetriesWithDetections.forEach {
            tested.processPPETelemetry(it, eventingSettings)
        }

        // When
        tested.processPPETelemetry(telemetryWithNoPeople, eventingSettings)

        // Then
        verify {
            listOf(mockedEventProcessor, mockedAlarmEndedProcessor) wasNot called
        }
    }

    private fun randomPersonDetections() = PersonDetections(
        vestPPEStatus = TelemetryPPEStatus.entries.random(),
        hatPPEStatus = TelemetryPPEStatus.entries.random()
    )

    private fun Iterable<PersonDetections>.countTotalMissingItems() = sumOf { detections ->
        listOf(detections.vestPPEStatus, detections.hatPPEStatus).count { it == TelemetryPPEStatus.NOT_DETECTED }
    }

    private fun createTelemetryWithFixedPeople(
        streamId: String,
        people: Map<Long, PersonDetections>,
        timestamp: OffsetDateTime
    ) = PPETelemetry(
        streamId = streamId,
        people = people.map { (id, detections) ->
            createRandomPPEPersonTelemetry(
                personId = id,
                hardHatStatus = detections.hatPPEStatus,
                vestStatus = detections.vestPPEStatus
            )
        },
        timestamp = timestamp
    )

    private data class PersonDetections(val vestPPEStatus: TelemetryPPEStatus, val hatPPEStatus: TelemetryPPEStatus)

    private fun singlePersonSingleStreamSource() =
        PPEEventServiceTestSources.SingleStreamAndSinglePerson.ppeEventingSource()
}
