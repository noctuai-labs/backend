package com.noctuai.standalone.service.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsSettingsNotFoundException
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.standalone.service.service.analytics.AnalyticsEventingSettingsCacheServiceImpl
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional
import java.util.UUID

internal class AnalyticsEventingSettingsCacheServiceImplTest {
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository = mockk()

    private val tested = AnalyticsEventingSettingsCacheServiceImpl(analyticsEventingSettingsRepository)

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Nested
    inner class GetAnalyticsEventingSettingsTests {

        @Test
        fun `should get cached settings when asking multiple times`() {
            // Given
            val streamId = UUID.randomUUID().toString()
            val analyticsType = AnalyticsType.FallDetection
            every {
                analyticsEventingSettingsRepository.findById(
                    AnalyticsEventingSettingsId(
                        streamId,
                        analyticsType
                    )
                )
            } answers { Optional.of(AnalyticsEventingSettings(firstArg())) }

            // When
            repeat(5) {
                tested.getEventingSettings(streamId, analyticsType)
            }
            val eventingSettings = tested.getEventingSettings(streamId, analyticsType)

            // Then
            assertNotNull(eventingSettings)
            assertNotNull(eventingSettings.delayTimeSeconds)

            verify(exactly = 1) { analyticsEventingSettingsRepository.findById(any()) }
        }

        @Test
        fun `should throw AnalyticsSettingsNotFoundException when analytics settings not exists`() {
            // Given
            val streamId = UUID.randomUUID().toString()
            val analyticsType = AnalyticsType.FallDetection
            every {
                analyticsEventingSettingsRepository.findById(
                    AnalyticsEventingSettingsId(
                        streamId,
                        analyticsType
                    )
                )
            } returns Optional.empty()

            // Expect
            assertThrows<AnalyticsSettingsNotFoundException> {
                tested.getEventingSettings(streamId, analyticsType)
            }
        }
    }

    @Nested
    inner class ClearAnalyticsEventingSettingsCacheTests {

        @Test
        fun `should clear cached settings`() {
            // Given
            val streamId = UUID.randomUUID().toString()
            val analyticsType = AnalyticsType.FallDetection
            every {
                analyticsEventingSettingsRepository.findById(
                    AnalyticsEventingSettingsId(
                        streamId,
                        analyticsType
                    )
                )
            } answers { Optional.of(AnalyticsEventingSettings(firstArg())) }
            tested.getEventingSettings(streamId, analyticsType)
            verify(exactly = 1) { analyticsEventingSettingsRepository.findById(any()) }

            // When
            tested.clearEventingSettings(streamId, analyticsType)

            // Then
            val eventingSettings = tested.getEventingSettings(streamId, analyticsType)
            assertNotNull(eventingSettings)
            assertNotNull(eventingSettings.delayTimeSeconds)
            verify(exactly = 2) { analyticsEventingSettingsRepository.findById(any()) }
        }
    }
}
