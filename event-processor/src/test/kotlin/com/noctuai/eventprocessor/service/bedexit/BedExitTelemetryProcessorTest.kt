package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.service.bedexit.detection.OccupiedBedDetectionService
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitAlarmingEventSmoothingService
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitTelemetrySmoothingService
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
class BedExitTelemetryProcessorTest {
    private val bedExitTelemetrySmoothingService = mockk<BedExitTelemetrySmoothingService>()
    private val bedExitEventSmoothingService = mockk<BedExitAlarmingEventSmoothingService>(relaxed = true)
    private val occupiedBedDetectionService = mockk<OccupiedBedDetectionService>(relaxed = true)
    private val analyticsEventingSettingsCacheService = mockk<AnalyticsEventingSettingsCacheService>()

    private val tested = BedExitTelemetryProcessor(
        bedExitTelemetrySmoothingService = bedExitTelemetrySmoothingService,
        bedExitEventSmoothingService = bedExitEventSmoothingService,
        occupiedBedDetectionService = occupiedBedDetectionService,
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should delegate processing to bed exit services for telemetry with BedExit data`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                bedExit = TelemetryProvider.BedExitInstruction(enabled = true)
            )
        )
        val testTelemetryBedsState = TelemetryBedsState(5, 5)
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(testTelemetryDTO.streamId, AnalyticsType.BedExit)
        } returns createSampleEventingSettingsDTO()

        every {
            occupiedBedDetectionService.performTelemetryAnalysis(testTelemetryDTO.analytics.bedExit!!.value)
        } returns testTelemetryBedsState

        val expectedBedExitTelemetry = BedExitTelemetry(
            streamId = testTelemetryDTO.streamId,
            bedsState = testTelemetryBedsState,
            telemetryData = testTelemetryDTO
        )
        val mockedSmoothedTelemetry = expectedBedExitTelemetry.copy(
            bedsState = expectedBedExitTelemetry.bedsState.copy(occupiedBedsCount = 7)
        )
        every {
            bedExitTelemetrySmoothingService.smoothOutBedTelemetry(expectedBedExitTelemetry)
        } returns mockedSmoothedTelemetry

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify(exactly = 1) {
            bedExitTelemetrySmoothingService.smoothOutBedTelemetry(expectedBedExitTelemetry)
            bedExitEventSmoothingService.coordinateBedExitEvents(mockedSmoothedTelemetry)
        }
    }

    @Test
    fun `should skip processing for telemetries not having BedExit data`() = runTest {
        // Given
        val fireSmokeTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fireSmoke = TelemetryProvider.FireInstruction(enabled = true)
            )
        )
        val fallDetectionTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fallDetection = TelemetryProvider.FallDetectionInstruction(enabled = true)
            )
        )
        val ppeTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                ppe = TelemetryProvider.PPEInstruction(enabled = true)
            )
        )
        val telemetries = listOf(fireSmokeTelemetry, fallDetectionTelemetry, ppeTelemetry)
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(any(), AnalyticsType.BedExit)
        } returns createSampleEventingSettingsDTO()

        // When
        telemetries.forEach { tested.processTelemetry(it) }

        // Then
        verify {
            bedExitTelemetrySmoothingService wasNot called
            bedExitEventSmoothingService wasNot called
            occupiedBedDetectionService wasNot called
        }
    }

    @Test
    fun `should skip alarming processing when alarming is disabled`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                bedExit = TelemetryProvider.BedExitInstruction(enabled = true)
            )
        )
        val testTelemetryBedsState = TelemetryBedsState(5, 5)
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(testTelemetryDTO.streamId, AnalyticsType.BedExit)
        } returns createSampleEventingSettingsDTO(alarmingEnabled = false)

        every {
            occupiedBedDetectionService.performTelemetryAnalysis(testTelemetryDTO.analytics.bedExit!!.value)
        } returns testTelemetryBedsState

        val expectedBedExitTelemetry = BedExitTelemetry(
            streamId = testTelemetryDTO.streamId,
            bedsState = testTelemetryBedsState,
            telemetryData = testTelemetryDTO
        )
        val mockedSmoothedTelemetry = expectedBedExitTelemetry.copy(
            bedsState = expectedBedExitTelemetry.bedsState.copy(occupiedBedsCount = 7)
        )
        every {
            bedExitTelemetrySmoothingService.smoothOutBedTelemetry(expectedBedExitTelemetry)
        } returns mockedSmoothedTelemetry

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify {
            bedExitTelemetrySmoothingService wasNot called
            bedExitEventSmoothingService wasNot called
            occupiedBedDetectionService wasNot called
        }
    }
}
