package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.extensions.toFallDetectionTelemetryOrNull
import com.noctuai.persistence.generators.TelemetryProvider
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import java.util.UUID

@TestInstance(Lifecycle.PER_CLASS)
class FallDetectionTelemetryProcessorTest {
    private val fallDetectionEventService = mockk<FallDetectionAlarmingEventService>(relaxed = true)
    private val fallDetectionSmoothingService = mockk<FallDetectionSmoothingService>()
    private val fallDetectionMetadataService = mockk<FallDetectionMetadataService>(relaxed = true)
    private val analyticsEventingSettingsCacheService = mockk<AnalyticsEventingSettingsCacheService>(relaxed = true)

    private val tested = FallDetectionTelemetryProcessor(
        fallDetectionEventService = fallDetectionEventService,
        fallDetectionSmoothingService = fallDetectionSmoothingService,
        fallDetectionMetadataService = fallDetectionMetadataService,
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should delegate processing to fall detection services for telemetry with FallDetection data`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fallDetection = TelemetryProvider.FallDetectionInstruction(
                    enabled = true,
                    postures = List(10) { TelemetryFallDetectionPostureType.entries.random() }
                )
            )
        )
        val eventingSettings = createSampleEventingSettingsDTO()
        val fallDetectionTelemetry = testTelemetryDTO.toFallDetectionTelemetryOrNull()!!
        val mockedSmoothingResult = FallDetectionSmoothingResult(
            currentFallConfidence = fallDetectionTelemetry.detectedPeople.maxOf { it.fallConfidence },
            telemetryTimestamp = testTelemetryDTO.timestamp,
            detectionThreshold = 0.5f
        )
        every { fallDetectionSmoothingService.processTelemetry(fallDetectionTelemetry) } returns mockedSmoothingResult
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(
                testTelemetryDTO.streamId,
                AnalyticsType.FallDetection
            )
        } returns eventingSettings

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify(exactly = 1) {
            fallDetectionSmoothingService.processTelemetry(fallDetectionTelemetry)
            fallDetectionEventService.coordinateEvents(
                telemetry = fallDetectionTelemetry,
                smoothingResult = mockedSmoothingResult,
                eventingSettings = eventingSettings
            )
            fallDetectionMetadataService.notifyAboutTelemetryUpdate(
                streamId = testTelemetryDTO.streamId,
                fallDetectionSmoothingResult = mockedSmoothingResult,
                numberOfPeopleOnFrame = fallDetectionTelemetry.detectedPeople.size,
                eventingSettings = eventingSettings
            )
        }
    }

    @Test
    fun `should skip processing for telemetries not having FallDetection data`() = runTest {
        // Given
        val fireSmokeTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fireSmoke = TelemetryProvider.FireInstruction(enabled = true)
            )
        )
        val bedExitTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                bedExit = TelemetryProvider.BedExitInstruction(enabled = true)
            )
        )
        val ppeTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                ppe = TelemetryProvider.PPEInstruction(enabled = true)
            )
        )
        val telemetries = listOf(fireSmokeTelemetry, bedExitTelemetry, ppeTelemetry)

        // When
        telemetries.forEach { tested.processTelemetry(it) }

        // Then
        verify {
            fallDetectionEventService wasNot called
            fallDetectionSmoothingService wasNot called
            fallDetectionMetadataService wasNot called
        }
    }

    @Test
    fun `should skip alarming processing for alarming not enabled FallDetection data`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fallDetection = TelemetryProvider.FallDetectionInstruction(
                    enabled = true,
                    postures = List(10) { TelemetryFallDetectionPostureType.entries.random() }
                )
            )
        )
        val fallDetectionTelemetry = testTelemetryDTO.toFallDetectionTelemetryOrNull()!!
        val mockedSmoothingResult = FallDetectionSmoothingResult(
            currentFallConfidence = fallDetectionTelemetry.detectedPeople.maxOf { it.fallConfidence },
            telemetryTimestamp = testTelemetryDTO.timestamp,
            detectionThreshold = 0.5f
        )
        every { fallDetectionSmoothingService.processTelemetry(fallDetectionTelemetry) } returns mockedSmoothingResult
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(
                testTelemetryDTO.streamId,
                AnalyticsType.FallDetection
            )
        } returns createSampleEventingSettingsDTO(alarmingEnabled = false)

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify {
            fallDetectionEventService wasNot called
        }
    }
}
