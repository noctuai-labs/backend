package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.service.falldetection.FallDetectionMetadataService
import com.noctuai.eventprocessor.service.firesmoke.FireSmokeMetadataService
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.api.assertThrows

@TestInstance(Lifecycle.PER_CLASS)
class AnalyticsMetadataStrategyHandlerTest {
    private val fireSmokeMetadataService = mockk<FireSmokeMetadataService>(relaxed = true) {
        every { supportedAnalytics } returns enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)
    }
    private val fallDetectionMetadataService = mockk<FallDetectionMetadataService> {
        every { supportedAnalytics } returns enumSetOf(AnalyticsType.FallDetection)
    }

    @Test
    fun `should return proper metadata service as strategy for supported analytics type`() {
        // Given
        val tested = AnalyticsMetadataStrategyHandler(setOf(fireSmokeMetadataService, fallDetectionMetadataService))
        val expectedServicesPerAnalyticsType = mapOf(
            AnalyticsType.FallDetection to fallDetectionMetadataService,
            AnalyticsType.FireSmoke to fireSmokeMetadataService,
            AnalyticsType.FireSmokeTunnel to fireSmokeMetadataService
        )

        // When
        val actualServicesPerAnalytics =
            listOf(AnalyticsType.FallDetection, AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)
                .associateWith { tested.strategyFor(it) }

        // Then
        assertThat(actualServicesPerAnalytics).isEqualTo(expectedServicesPerAnalyticsType)
    }

    @Test
    fun `should throw UnsupportedAnalyticsException when getting strategy of unsupported analytics type`() {
        // Given
        val tested = AnalyticsMetadataStrategyHandler(setOf(fireSmokeMetadataService))
        val unsupportedAnalyticsType = AnalyticsType.BedExit

        // Expect
        assertThrows<UnsupportedAnalyticsOperationException> {
            tested.strategyFor(unsupportedAnalyticsType)
        }
    }
}
