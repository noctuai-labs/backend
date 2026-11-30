package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.extensions.toFireSmokeTelemetryOrNull
import com.noctuai.eventprocessor.service.reporting.ReportingJobOrchestrationService
import com.noctuai.persistence.generators.TelemetryProvider
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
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
class FireSmokeTelemetryProcessorTest {
    private val fireSmokeEventService = mockk<FireSmokeAlarmingEventService>(relaxed = true)
    private val fireSmokeMetadataService = mockk<FireSmokeMetadataService>(relaxed = true)
    private val analyticsEventingSettingsCacheService = mockk<AnalyticsEventingSettingsCacheService>()
    private val reportingJobOrchestrationService = mockk<ReportingJobOrchestrationService>(relaxed = true)

    private val tested = FireSmokeTelemetryProcessor(
        fireSmokeEventService = fireSmokeEventService,
        fireSmokeMetadataService = fireSmokeMetadataService,
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should delegate processing to fire smoke services for telemetry with FireSmoke or FireSmokeTunnel data`() =
        runTest {
            // Given
            val streamId = UUID.randomUUID().toString()
            val testEventingSettings = createSampleEventingSettingsDTO()
            val fireSmokeTelemetry = TelemetryProvider.generateTelemetryDTO(
                streamId = streamId,
                instruction = TelemetryProvider.TelemetryInstruction(
                    fireSmoke = TelemetryProvider.FireInstruction(enabled = true)
                )
            )
            val fireSmokeTunnelTelemetry = TelemetryProvider.generateTelemetryDTO(
                streamId = streamId,
                instruction = TelemetryProvider.TelemetryInstruction(
                    fireSmokeTunnel = TelemetryProvider.FireInstruction(enabled = true)
                )
            )
            val telemetries = listOf(fireSmokeTelemetry, fireSmokeTunnelTelemetry)
            val expectedFireSmokeTelemetries = telemetries.map { it.toFireSmokeTelemetryOrNull()!! }

            every {
                analyticsEventingSettingsCacheService.getEventingSettings(streamId, AnalyticsType.FireSmokeTunnel)
            } returns testEventingSettings
            every {
                analyticsEventingSettingsCacheService.getEventingSettings(streamId, AnalyticsType.FireSmoke)
            } returns testEventingSettings

            // When
            telemetries.forEach { tested.processTelemetry(it) }

            // Then
            expectedFireSmokeTelemetries.forEach {
                verify {
                    fireSmokeEventService.coordinateEvents(it, testEventingSettings)
                    fireSmokeMetadataService.updateAnalyticsMetadata(it, testEventingSettings)
                }
            }
            confirmVerified(fireSmokeEventService, fireSmokeMetadataService)
        }

    @Test
    fun `should not delegate processing to alarming event service for telemetry with FireSmokeTunnel data when alarming not enabled`() =
        runTest {
            // Given
            val streamId = UUID.randomUUID().toString()
            val testEventingSettings = createSampleEventingSettingsDTO(alarmingEnabled = false)
            val telemetry = TelemetryProvider.generateTelemetryDTO(
                streamId = streamId,
                instruction = TelemetryProvider.TelemetryInstruction(
                    fireSmokeTunnel = TelemetryProvider.FireInstruction(enabled = true)
                )
            )
            val expectedFireSmokeTelemetry = telemetry.toFireSmokeTelemetryOrNull()!!

            every {
                analyticsEventingSettingsCacheService.getEventingSettings(streamId, AnalyticsType.FireSmokeTunnel)
            } returns testEventingSettings

            // When
            tested.processTelemetry(telemetry)

            // Then
            verify(exactly = 1) {
                fireSmokeMetadataService.updateAnalyticsMetadata(expectedFireSmokeTelemetry, testEventingSettings)
            }

            verify { fireSmokeEventService wasNot called }
        }

    @Test
    fun `should skip processing for telemetries not having FireSmoke nor FireSmokeTunnel data`() = runTest {
        // Given
        val bedExitTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                bedExit = TelemetryProvider.BedExitInstruction(enabled = true)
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
        val telemetries = listOf(bedExitTelemetry, fallDetectionTelemetry, ppeTelemetry)

        // When
        telemetries.forEach { tested.processTelemetry(it) }

        // Then
        verify {
            fireSmokeEventService wasNot called
            fireSmokeMetadataService wasNot called
        }
    }

    @Test
    fun `should not delegate processing to reporting service for telemetries not having FireBased data`() = runTest {
        // Given
        val bedExitTelemetry = TelemetryProvider.generateTelemetryDTO(
            streamId = UUID.randomUUID().toString(),
            instruction = TelemetryProvider.TelemetryInstruction(
                bedExit = TelemetryProvider.BedExitInstruction(enabled = true)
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
        val telemetries = listOf(bedExitTelemetry, fallDetectionTelemetry, ppeTelemetry)

        // When
        telemetries.forEach { tested.processTelemetry(it) }

        // Then
        verify {
            reportingJobOrchestrationService wasNot called
        }
    }
}
