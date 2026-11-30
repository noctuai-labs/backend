package com.noctuai.standalone.webapp.controller

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.random.Random

internal class AvailableAnalyticsControllerTest {
    private val availableAnalyticsService: AvailableAnalyticsService = mockk(relaxed = true)

    private val tested = AvailableAnalyticsController(availableAnalyticsService)

    @Test
    fun `should return available analytics`() {
        // Given
        val availableAnalytics = AnalyticsType.entries
            .shuffled()
            .drop(Random.nextInt(AnalyticsType.entries.size))
            .associateWith { Random.nextInt(10) }

        val expectedResult = AvailableAnalyticsDTO(availableAnalytics)

        every { availableAnalyticsService.getRemainingAvailableAnalytics() } returns availableAnalytics

        // When
        val result = tested.getAvailableAnalytics()

        // Then
        assertThat(result).isEqualTo(expectedResult)
    }
}
