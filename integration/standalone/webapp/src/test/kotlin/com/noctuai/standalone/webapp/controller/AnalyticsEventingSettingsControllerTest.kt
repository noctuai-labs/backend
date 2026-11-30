package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.standalone.service.service.analytics.AnalyticsEventingSettingsService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class AnalyticsEventingSettingsControllerTest {
    private val analyticsEventingSettingsService: AnalyticsEventingSettingsService = mockk(relaxed = true)

    private val tested = AnalyticsEventingSettingsController(analyticsEventingSettingsService)

    @Test
    fun `should return eventing settings`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsType = AnalyticsType.PPE
        val minEventSeconds = 5
        val nextEventCooldown = 10
        val expectedEventingSettings = createSampleEventingSettingsDTO(minEventSeconds, nextEventCooldown)
        every {
            analyticsEventingSettingsService.getEventingSettings(streamId, analyticsType)
        } returns createSampleEventingSettingsDTO(minEventSeconds, nextEventCooldown)

        // When
        val result = tested.getAnalyticsSettings(streamId, analyticsType)

        // Then
        assertEquals(expectedEventingSettings, result)
    }

    @Test
    fun `should delegate update to analytics eventing settings service`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsType = AnalyticsType.PPE
        val analyticsSettingsDTO = createSampleEventingSettingsDTO(5, 10)
        // When
        tested.updateAnalyticsSettings(streamId, analyticsType, analyticsSettingsDTO)

        // Then
        verify { analyticsEventingSettingsService.updateEventingSettings(streamId, analyticsType, analyticsSettingsDTO) }
    }
}
