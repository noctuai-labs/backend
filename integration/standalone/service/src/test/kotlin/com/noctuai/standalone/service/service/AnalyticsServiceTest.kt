package com.noctuai.standalone.service.service

import com.noctuai.commons.dto.FallDetectionAnalyticsDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.FireBasedAnalyticsDTO
import com.noctuai.commons.dto.FireBasedAnalyticsUpdateDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.commons.utils.collection.DEFAULT_INCLUSION_AREA
import com.noctuai.commons.utils.collection.STREAM_URL
import com.noctuai.commons.utils.collection.UNSCALED_ANALYTICS_THRESHOLD
import com.noctuai.commons.utils.collection.UNSCALED_ANALYTICS_THRESHOLD_2
import com.noctuai.commons.utils.collection.ZONED_DEFAULT_INCLUSION_AREA_AS_LIST
import com.noctuai.eventprocessor.service.AnalyticsMetadataStrategyHandler
import com.noctuai.eventprocessor.service.bedexit.BedExitEventSettingsCache
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.loadbalancer.service.LoadbalancerService
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.extensions.updateByDTO
import com.noctuai.standalone.service.service.analytics.AnalyticsEventingSettingsService
import com.noctuai.standalone.service.service.analytics.AnalyticsService
import com.noctuai.standalone.service.utils.TEST_STREAM_NAME
import com.noctuai.standalone.service.utils.prepareVPABox
import io.mockk.clearAllMocks
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertIterableEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows

internal class AnalyticsServiceTest {
    private val streamRepository: StreamRepository = mockk()
    private val analyticsRepository: AnalyticsRepository = mockk()
    private val analyticsLicenseService: AnalyticsLicenseService = mockk()
    private val loadbalancerService: LoadbalancerService = mockk(relaxed = true)
    private val analyticSettingsServiceImpl: AnalyticsEventingSettingsService = mockk(relaxed = true)
    private val analyticsMetadataStrategyHandler: AnalyticsMetadataStrategyHandler = mockk()
    private val bedExitEventSettingsCache: BedExitEventSettingsCache = mockk()
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService = mockk(relaxed = true)

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    private val tested = AnalyticsService(
        streamRepository = streamRepository,
        analyticsRepository = analyticsRepository,
        analyticsEventingSettingsService = analyticSettingsServiceImpl,
        bedExitEventSettingsCache = bedExitEventSettingsCache,
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService,
        loadbalancerService = loadbalancerService,
        analyticsLicenseService = analyticsLicenseService,
        analyticsMetadataStrategyHandler = analyticsMetadataStrategyHandler
    )

    @Nested
    @DisplayName("updateAnalytics")
    inner class UpdateAnalyticsTest {
        @Test
        fun `should update fall analytics successfully`() {
            // Given
            val analyticsType = AnalyticsType.FallDetection
            val vpaBox = prepareVPABox(listOf(analyticsType))
            val stream = Stream(name = TEST_STREAM_NAME, url = STREAM_URL, vpaBox = vpaBox)
            val streamId = stream.id
            val analytics = Analytics.forType(analyticsType, stream).apply { enabled = true }
            val analyticsUpdateDTO = FallDetectionAnalyticsUpdateDTO(
                threshold = UNSCALED_ANALYTICS_THRESHOLD,
                detectorThreshold = UNSCALED_ANALYTICS_THRESHOLD_2,
                inclusionZones = ZONED_DEFAULT_INCLUSION_AREA_AS_LIST,
                exclusionZones = ZONED_DEFAULT_INCLUSION_AREA_AS_LIST
            )

            every { streamRepository.existsById(streamId) } answers { true }
            every {
                analyticsRepository.findByStreamIdAndType(streamId, analyticsType)
            } returns analytics
            every { analyticsRepository.save(any()) } returnsArgument 0

            // When
            val result = tested.updateAnalytics(streamId, analyticsUpdateDTO)

            // Then
            verify(exactly = 1) {
                analyticsRepository.save(
                    match {
                        it.type == AnalyticsType.FallDetection
                    }
                )
            }
            verify(exactly = 1) {
                analyticsDetectionSettingsCacheService.updateCachedSettings(
                    analytics = analytics.updateByDTO(analyticsUpdateDTO),
                    streamId = streamId
                )
            }
            result as FallDetectionAnalyticsDTO
            assertIterableEquals(ZONED_DEFAULT_INCLUSION_AREA_AS_LIST, result.inclusionZones)
            assertIterableEquals(ZONED_DEFAULT_INCLUSION_AREA_AS_LIST, result.exclusionZones)
            assertAll(
                { assertEquals(AnalyticsType.FallDetection, result.type) },
                { assertEquals(UNSCALED_ANALYTICS_THRESHOLD, result.threshold) },
                { assertEquals(UNSCALED_ANALYTICS_THRESHOLD_2, result.detectorThreshold) }
            )
            coVerify(exactly = 1) { loadbalancerService.handleStateUpdate(stream.vpaBox!!.id) }
        }

        @Test
        fun `should update fire analytics successfully`() {
            // Given
            val analyticsType = AnalyticsType.FireSmokeTunnel
            val vpaBox = prepareVPABox(listOf(analyticsType))
            val stream = Stream(name = TEST_STREAM_NAME, url = STREAM_URL, vpaBox = vpaBox)
            val streamId = stream.id
            val analyticsUpdateDTO = FireBasedAnalyticsUpdateDTO(
                fireThreshold = UNSCALED_ANALYTICS_THRESHOLD,
                smokeThreshold = UNSCALED_ANALYTICS_THRESHOLD_2,
                roi = DEFAULT_INCLUSION_AREA,
                type = analyticsType
            )

            every { streamRepository.existsById(streamId) } answers { true }
            every {
                analyticsRepository.findByStreamIdAndType(streamId, analyticsType)
            } returns Analytics.forType(analyticsType, stream).apply { enabled = true }
            every { analyticsRepository.save(any()) } answers { firstArg() }

            // When
            val result = tested.updateAnalytics(streamId, analyticsUpdateDTO)

            // Then
            result as FireBasedAnalyticsDTO
            assertIterableEquals(DEFAULT_INCLUSION_AREA, result.roi)
            assertAll(
                { assertEquals(AnalyticsType.FireSmokeTunnel, result.type) },
                { assertEquals(UNSCALED_ANALYTICS_THRESHOLD, result.fireThreshold) },
                { assertEquals(UNSCALED_ANALYTICS_THRESHOLD_2, result.smokeThreshold) }
            )
        }
    }

    @Nested
    @DisplayName("getAnalytics")
    inner class GetAnalyticsTests {
        @Test
        fun `should get specified analytics`() {
            // Given
            val stream = Stream(name = TEST_STREAM_NAME, url = STREAM_URL)
            val analyticsType = AnalyticsType.FallDetection
            every { streamRepository.existsById(stream.id) } returns true
            every {
                analyticsRepository.findByStreamIdAndType(stream.id, analyticsType)
            } returns Analytics.forType(analyticsType, stream)

            // When
            val analytics = tested.getAnalytics(stream.id, analyticsType)

            // Then
            assertNotNull(analytics)
            assertEquals(analyticsType, analytics.type)
        }

        @Test
        fun `should throw AnalyticsNotFoundException if analytics not exists`() {
            // Given
            val stream = Stream(name = TEST_STREAM_NAME, url = STREAM_URL)
            val analyticsType = AnalyticsType.FallDetection
            every { streamRepository.existsById(stream.id) } returns true
            every { analyticsRepository.findByStreamIdAndType(stream.id, analyticsType) } returns null

            // Expect
            assertThrows<AnalyticsNotFoundException> {
                tested.getAnalytics(stream.id, analyticsType)
            }
        }
    }
}
