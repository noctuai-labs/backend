package com.noctuai.standalone.service.service

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsSettingsAlreadyExistsException
import com.noctuai.commons.exception.AnalyticsSettingsNotFoundException
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.collection.TEST_STREAM_URL
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.service.AlarmingEventStrategyHandler
import com.noctuai.eventprocessor.service.reporting.ReportingJobOrchestrationService
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.service.analytics.AnalyticsEventingSettingsService
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional
import java.util.UUID

class AnalyticsEventingSettingsServiceTest {
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService = mockk(relaxed = true)
    private val streamRepository: StreamRepository = mockk(relaxed = true)
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository = mockk(relaxed = true)
    private val reportingJobOrchestrationService: ReportingJobOrchestrationService = mockk(relaxed = true)
    private val alarmingEventStrategyHandler: AlarmingEventStrategyHandler = mockk(relaxed = true)

    private val tested: AnalyticsEventingSettingsService = AnalyticsEventingSettingsService(
        analyticsEventingSettingsCacheService = analyticsEventingSettingsCacheService,
        streamRepository = streamRepository,
        analyticsEventingSettingsRepository = analyticsEventingSettingsRepository,
        reportingJobOrchestrationService = reportingJobOrchestrationService,
        alarmingEventStrategyHandler = alarmingEventStrategyHandler
    )

    @BeforeEach
    fun setUp() {
        every { analyticsEventingSettingsRepository.save(any()) } answers { firstArg() }
        justRun { analyticsEventingSettingsCacheService.clearEventingSettings(any(), any()) }
    }

    @Nested
    @DisplayName("updateAnalyticsSettings")
    inner class UpdateAnalyticsEventingSettingsTests {
        @Test
        fun `should update analytics settings`() {
            // Given
            val analyticsType = AnalyticsType.FireSmokeTunnel
            val stream = Stream(
                name = TEST_STREAM_NAME,
                url = TEST_STREAM_URL
            )
            val streamId = stream.id
            val expectedEventingSettingsDTO = createSampleEventingSettingsDTO(
                minEventSeconds = 8,
                nextEventCooldownSeconds = 4,
                analysedTimeFrameSeconds = 300,
                analysisIntervalSeconds = 300
            )
            val analyticsEventingSettingsEntity = AnalyticsEventingSettings(
                id = AnalyticsEventingSettingsId(streamId, AnalyticsType.FireSmokeTunnel)
            )
            every { streamRepository.findById(streamId) } returns Optional.of(stream)
            every {
                analyticsEventingSettingsRepository.findById(AnalyticsEventingSettingsId(streamId, analyticsType))
            } returns Optional.of(analyticsEventingSettingsEntity)

            // When
            val eventingSettings = tested.updateEventingSettings(
                streamId = streamId,
                analyticsType = analyticsType,
                updatedSettings = expectedEventingSettingsDTO
            )

            // Then
            assertEquals(expectedEventingSettingsDTO, eventingSettings)
        }
    }

    @Nested
    @DisplayName("addAnalyticsSettings")
    inner class AddAnalyticsEventingSettingsTests {
        @Test
        fun `should add initial analytics settings`() {
            // Given
            val streamId = "${UUID.randomUUID()}/${UUID.randomUUID()}"
            val analyticsType = AnalyticsType.FallDetection
            val settingsId = AnalyticsEventingSettingsId(streamId, analyticsType)
            every { analyticsEventingSettingsRepository.existsById(settingsId) } returns false
            val expectedEventingSettings = createSampleEventingSettingsDTO(
                minEventSeconds = 5,
                nextEventCooldownSeconds = 5,
                analysedTimeFrameSeconds = 300,
                analysisIntervalSeconds = 300
            )
            val savedSettingsSlot = slot<AnalyticsEventingSettings>()
            every { analyticsEventingSettingsRepository.save(capture(savedSettingsSlot)) } returnsArgument 0
            every {
                analyticsEventingSettingsRepository.findById(settingsId)
            } answers {
                Optional.ofNullable(savedSettingsSlot.captured.takeIf { it.id == settingsId })
            }

            // When
            tested.addInitialAnalyticsEventingSettings(streamId, analyticsType)
            val eventingSettings = tested.getEventingSettings(streamId, analyticsType)

            // Then
            verify { analyticsEventingSettingsRepository.save(any()) }
            assertEquals(expectedEventingSettings, eventingSettings)
        }

        @Test
        fun `should throw AnalyticsSettingsAlreadyExistsException if analytics settings already exists for stream`() {
            // Given
            val streamId = "${UUID.randomUUID()}/${UUID.randomUUID()}"
            val analyticsType = AnalyticsType.FallDetection
            every { analyticsEventingSettingsRepository.existsById(any()) } returns true

            // Expect
            assertThrows<AnalyticsSettingsAlreadyExistsException> {
                tested.addInitialAnalyticsEventingSettings(streamId, analyticsType)
            }
        }
    }

    @Nested
    @DisplayName("getAnalyticsSettings")
    inner class GetAnalyticsEventingSettingsTests {
        @Test
        fun `should get settings fo specified analytics`() {
            // Given
            val streamId = "${UUID.randomUUID()}/${UUID.randomUUID()}"
            val analyticsType = AnalyticsType.FallDetection
            val settingsId = AnalyticsEventingSettingsId(streamId, analyticsType)
            every {
                analyticsEventingSettingsRepository.findById(settingsId)
            } answers { Optional.of(AnalyticsEventingSettings(firstArg())) }
            val expectedEventingSettings = createSampleEventingSettingsDTO(
                minEventSeconds = 5,
                nextEventCooldownSeconds = 5,
                analysedTimeFrameSeconds = 300,
                analysisIntervalSeconds = 300
            )

            // When
            val eventingSettings = tested.getEventingSettings(streamId, analyticsType)

            // Then
            assertEquals(expectedEventingSettings, eventingSettings)
        }

        @Test
        fun `should throw AnalyticsSettingsNotFoundException if analytics settings not exists`() {
            // Given
            val streamId = "${UUID.randomUUID()}/${UUID.randomUUID()}"
            val analyticsType = AnalyticsType.FallDetection
            every {
                analyticsEventingSettingsRepository.findById(AnalyticsEventingSettingsId(streamId, analyticsType))
            } returns Optional.empty()

            // Expect
            assertThrows<AnalyticsSettingsNotFoundException> {
                tested.getEventingSettings(streamId, analyticsType)
            }
        }
    }
}
