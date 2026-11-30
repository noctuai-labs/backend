package com.noctuai.eventprocessor.service.ppe

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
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

class PPETelemetryProcessorTest {
    private val analyticsEventingSettingsCacheService = mockk<AnalyticsEventingSettingsCacheService>(relaxed = true)
    private val ppeMetadataService = mockk<PPEMetadataService>(relaxed = true)
    private val ppeEventService = mockk<PPEAlarmingEventService>(relaxed = true)

    private val tested = PPETelemetryProcessor(
        ppeEventService = ppeEventService,
        ppeMetadataService = ppeMetadataService,
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should delegate processing to PPE services for telemetry with PPE data`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                ppe = TelemetryProvider.PPEInstruction(
                    enabled = true,
                    people = List(10) {
                        TelemetryProvider.PPEPersonInstruction(
                            hatStatus = TelemetryPPEStatus.entries.random(),
                            vestStatus = TelemetryPPEStatus.entries.random()
                        )
                    }
                )
            )
        )
        val expectedPPETelemetry = PPETelemetry(
            streamId = testTelemetryDTO.streamId,
            people = testTelemetryDTO.analytics.ppe!!.value.people,
            timestamp = testTelemetryDTO.timestamp
        )
        val mockedEventingSettings = createSampleEventingSettingsDTO()
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(testTelemetryDTO.streamId, AnalyticsType.PPE)
        } returns mockedEventingSettings

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify(exactly = 1) {
            ppeMetadataService.updateMetadata(
                ppeTelemetry = expectedPPETelemetry,
                eventingSettings = mockedEventingSettings
            )
            ppeEventService.processPPETelemetry(
                ppeTelemetry = expectedPPETelemetry,
                eventingSettings = mockedEventingSettings
            )
        }
    }

    @Test
    fun `should skip processing for telemetries not having PPE data`() = runTest {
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
            ppeEventService wasNot called
            ppeMetadataService wasNot called
        }
    }

    @Test
    fun `should skip alarming processing for alarming disabled`() = runTest {
        // Given
        val testTelemetryDTO = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                ppe = TelemetryProvider.PPEInstruction(
                    enabled = true,
                    people = List(10) {
                        TelemetryProvider.PPEPersonInstruction(
                            hatStatus = TelemetryPPEStatus.entries.random(),
                            vestStatus = TelemetryPPEStatus.entries.random()
                        )
                    }
                )
            )
        )
        val mockedEventingSettings = createSampleEventingSettingsDTO(alarmingEnabled = false)
        every {
            analyticsEventingSettingsCacheService.getEventingSettings(testTelemetryDTO.streamId, AnalyticsType.PPE)
        } returns mockedEventingSettings

        // When
        tested.processTelemetry(testTelemetryDTO)

        // Then
        verify {
            ppeEventService wasNot called
        }
    }
}
