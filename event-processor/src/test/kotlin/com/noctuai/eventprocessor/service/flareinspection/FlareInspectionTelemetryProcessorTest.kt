package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.persistence.generators.TelemetryProvider
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.UUID

class FlareInspectionTelemetryProcessorTest {
    private val analyticsEventingSettingsCacheService = mockk<AnalyticsEventingSettingsCacheService>()
    private val flareInspectionMetadataService = mockk<FlareInspectionMetadataService>(relaxed = true)
    private val flareInspectionAlarmingEventService = mockk<FlareInspectionAlarmingEventService>(relaxed = true)

    private val tested = FlareInspectionTelemetryProcessor(
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService,
        flareInspectionMetadataService = flareInspectionMetadataService,
        flareInspectionAlarmingEventService = flareInspectionAlarmingEventService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should delegate processing to FlareInspection services for telemetry with FlareInspection data`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                flareInspection = TelemetryProvider.FlareInspectionInstruction(enabled = true)
            )
        )
        val expectedFlareInspectionTelemetry = FlareInspectionTelemetry(
            streamId = testTelemetryDTO.streamId,
            timestamp = testTelemetryDTO.timestamp,
            monitoringZones = testTelemetryDTO.analytics.flareInspection!!.value.monitoringZones
        )
        val mockedEventingSettings = createSampleEventingSettingsDTO()

        every {
            analyticsEventingSettingsCacheService.getEventingSettings(
                testTelemetryDTO.streamId,
                AnalyticsType.FlareInspection
            )
        } returns mockedEventingSettings

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify(exactly = 1) {
            flareInspectionMetadataService.updateAnalyticsMetadata(
                telemetry = expectedFlareInspectionTelemetry,
                eventingSettings = mockedEventingSettings
            )
        }

        verify(exactly = 1) {
            flareInspectionAlarmingEventService.coordinateEvents(
                flareInspectionTelemetry = expectedFlareInspectionTelemetry,
                analyticsEventingSettingsDTO = mockedEventingSettings
            )
        }
    }

    @Test
    fun `should skip flare alarming processing when it is disabled`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                flareInspection = TelemetryProvider.FlareInspectionInstruction(enabled = true)
            )
        )
        val mockedEventingSettings = createSampleEventingSettingsDTO(
            alarmingEnabled = false
        )
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(
                testTelemetryDTO.streamId,
                AnalyticsType.FlareInspection
            )
        } returns mockedEventingSettings

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify { flareInspectionAlarmingEventService wasNot called }
    }

    @Test
    fun `should skip processing for telemetries not having Flare data`() = runTest {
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
        val fallDetectionTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                fallDetection = TelemetryProvider.FallDetectionInstruction(
                    enabled = true,
                    postures = List(10) { TelemetryFallDetectionPostureType.entries.random() }
                )
            )
        )
        val telemetries = listOf(fireSmokeTelemetry, bedExitTelemetry, fallDetectionTelemetry)

        // When
        telemetries.forEach { tested.processTelemetry(it) }

        // Then
        verify {
            flareInspectionMetadataService wasNot called
            flareInspectionAlarmingEventService wasNot called
        }
    }
}
