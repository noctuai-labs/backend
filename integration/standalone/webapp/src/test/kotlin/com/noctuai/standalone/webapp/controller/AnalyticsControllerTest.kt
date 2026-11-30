package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.dto.FallDetectionAnalyticsDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.FireBasedAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.DEFAULT_INCLUSION_AREA
import com.noctuai.commons.utils.collection.SAMPLE_ANALYTICS_THRESHOLD
import com.noctuai.commons.utils.collection.SAMPLE_ANALYTICS_THRESHOLD_2
import com.noctuai.commons.utils.collection.SAMPLE_EXCLUSION_AREA
import com.noctuai.commons.utils.collection.ZONED_DEFAULT_INCLUSION_AREA
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FireSmokeMetadata
import com.noctuai.eventprocessor.model.metadata.FireSmokeStates
import com.noctuai.eventprocessor.model.metadata.SingleFrameConfidences
import com.noctuai.eventprocessor.service.AnalyticsMetadataStrategyHandler
import com.noctuai.eventprocessor.service.firesmoke.FireSmokeMetadataService
import com.noctuai.standalone.service.service.analytics.AnalyticsService
import com.noctuai.standalone.webapp.model.FireMetadataDTO
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertIterableEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import java.math.BigDecimal
import java.util.UUID

internal class AnalyticsControllerTest {

    private val analyticsService = mockk<AnalyticsService>()
    private val fireSmokeMetadataService = mockk<FireSmokeMetadataService> {
        every { supportedAnalytics } returns enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)
    }
    private val tested = AnalyticsController(
        analyticsService = analyticsService,
        analyticsMetadataStrategyHandler = AnalyticsMetadataStrategyHandler(setOf(fireSmokeMetadataService))
    )

    @Test
    fun `should delegate update analytics to AnalyticsService`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val analyticsUpdateDTO = FallDetectionAnalyticsUpdateDTO(
            BigDecimal("0.5"),
            BigDecimal("0.7"),
            listOf(ZONED_DEFAULT_INCLUSION_AREA),
            listOf(SAMPLE_EXCLUSION_AREA)
        )
        val expectedUpdateResult = FallDetectionAnalyticsDTO(
            threshold = analyticsUpdateDTO.threshold,
            detectorThreshold = analyticsUpdateDTO.detectorThreshold,
            inclusionZones = analyticsUpdateDTO.inclusionZones,
            exclusionZones = analyticsUpdateDTO.exclusionZones
        )
        every { analyticsService.updateAnalytics(streamId, analyticsUpdateDTO) } returns expectedUpdateResult

        // When
        val result = tested.updateAnalytics(streamId, analyticsUpdateDTO)

        // Then
        verify { analyticsService.updateAnalytics(streamId, analyticsUpdateDTO) }
        result as FallDetectionAnalyticsDTO
        assertEquals(expectedUpdateResult, result)
    }

    @Test
    fun `should delegate getAnalytics to service and map correct response`() {
        // Given
        val streamId = UUID.randomUUID()

        every {
            analyticsService.getAnalytics(
                streamId.toString(),
                AnalyticsType.FireSmoke
            )
        } returns sampleFireSmokeAnalytics

        // When
        val response = tested.getAnalytics(streamId, AnalyticsType.FireSmoke)

        // Then
        verify(exactly = 1) {
            analyticsService.getAnalytics(
                streamId.toString(),
                AnalyticsType.FireSmoke
            )
        }
        response as FireBasedAnalyticsDTO
        assertAll(
            { assertEquals(AnalyticsType.FireSmoke, response.type) },
            { assertEquals(SAMPLE_ANALYTICS_THRESHOLD, response.fireThreshold) },
            { assertEquals(SAMPLE_ANALYTICS_THRESHOLD_2, response.smokeThreshold) },
            { assertIterableEquals(DEFAULT_INCLUSION_AREA, response.roi) }
        )
    }

    @Test
    fun `should delegate getAnalyticsMetadata to service and map correct response`() {
        // Given
        val streamId = UUID.randomUUID()
        val sampleFireSmokeAnalyticsMetadata = FireSmokeMetadata(
            singleFrameConfidences = SingleFrameConfidences(
                fireConfidence = BigDecimal.valueOf(0.534),
                smokeConfidence = BigDecimal.valueOf(0.92)
            ),
            smoothedEventStates = FireSmokeStates(
                fire = DeadTimeEventState.Active,
                smoke = DeadTimeEventState.Inactive
            )
        )

        every {
            fireSmokeMetadataService.getAnalyticsMetadata(
                streamId.toString(),
                AnalyticsType.FireSmoke
            )
        } returns sampleFireSmokeAnalyticsMetadata

        val expectedResponse = FireMetadataDTO(
            isFireDetected = sampleFireSmokeAnalyticsMetadata.smoothedEventStates.fire == DeadTimeEventState.Active,
            fireConfidence = sampleFireSmokeAnalyticsMetadata.singleFrameConfidences.fireConfidence,
            isSmokeDetected = sampleFireSmokeAnalyticsMetadata.smoothedEventStates.smoke == DeadTimeEventState.Active,
            smokeConfidence = sampleFireSmokeAnalyticsMetadata.singleFrameConfidences.smokeConfidence
        )

        // When
        val response = tested.getAnalyticsMetadata(streamId.toString(), AnalyticsType.FireSmoke)

        // Then
        verify(exactly = 1) {
            fireSmokeMetadataService.getAnalyticsMetadata(
                streamId.toString(),
                AnalyticsType.FireSmoke
            )
        }
        assertEquals(expectedResponse, response)
    }

    private val sampleFireSmokeAnalytics = FireBasedAnalyticsDTO(
        type = AnalyticsType.FireSmoke,
        fireThreshold = SAMPLE_ANALYTICS_THRESHOLD,
        smokeThreshold = SAMPLE_ANALYTICS_THRESHOLD_2,
        roi = DEFAULT_INCLUSION_AREA
    )
}
