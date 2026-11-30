package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.repository.AnalyticsRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID

class BedExitEventSettingsCacheTest {
    private val analyticsRepository: AnalyticsRepository = mockk()

    private val tested = BedExitEventSettingsCache(analyticsRepository)

    @Test
    fun `should get current bed exit event settings`() {
        // Given
        val testBedExitAnalytics = prepareTestBedExitAnalytics()

        // When
        tested.updateBedExitEventSettingsCache(
            testBedExitAnalytics.stream.id,
            testBedExitAnalytics
        )
        val result = tested.getBedExitSettings(testBedExitAnalytics.stream.id)

        // Then
        assertEquals(5, result.minBedEnterSeconds)
        assertEquals(5, result.minBedExitSeconds)
    }

    @Test
    fun `should update and get bed exit event settings if not exists`() {
        // Given
        val testBedExitAnalytics = prepareTestBedExitAnalytics()
        every {
            analyticsRepository.findByStreamIdAndType(
                testBedExitAnalytics.stream.id,
                testBedExitAnalytics.type
            )
        } returns testBedExitAnalytics

        // When
        val result = tested.getBedExitSettings(testBedExitAnalytics.stream.id)

        // Then
        assertEquals(5, result.minBedEnterSeconds)
        assertEquals(5, result.minBedExitSeconds)
    }

    @Test
    fun `should throw AnalyticsNotFoundException if analytics not exists`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        every {
            analyticsRepository.findByStreamIdAndType(
                streamId,
                AnalyticsType.BedExit
            )
        } returns null

        // When Then
        assertThrows<AnalyticsNotFoundException> {
            tested.getBedExitSettings(streamId)
        }
    }

    @Test
    fun `should update bed exit event settings`() {
        // Given
        val stream = Stream(url = "TEST_URL", name = TEST_STREAM_NAME)
        val testBedExitAnalytics = BedExitAnalytics(stream)
        val secondTestBedExitAnalytics = BedExitAnalytics(stream, minBedEnterSeconds = 20, minBedExitSeconds = 25)

        // When
        tested.updateBedExitEventSettingsCache(
            testBedExitAnalytics.stream.id,
            testBedExitAnalytics
        )
        tested.updateBedExitEventSettingsCache(
            testBedExitAnalytics.stream.id,
            secondTestBedExitAnalytics
        )
        val result = tested.getBedExitSettings(testBedExitAnalytics.stream.id)

        // Then
        assertEquals(20, result.minBedEnterSeconds)
        assertEquals(25, result.minBedExitSeconds)
    }

    @Test
    fun `should remove bed exit event settings for stream`() {
        // Given
        val testBedExitAnalytics = prepareTestBedExitAnalytics()

        // When
        tested.updateBedExitEventSettingsCache(
            testBedExitAnalytics.stream.id,
            testBedExitAnalytics
        )
        tested.removeBedExitSettings(testBedExitAnalytics.stream.id)

        // Then
        every {
            analyticsRepository.findByStreamIdAndType(
                testBedExitAnalytics.stream.id,
                testBedExitAnalytics.type
            )
        } returns testBedExitAnalytics
        tested.getBedExitSettings(testBedExitAnalytics.stream.id)
        verify(exactly = 1) {
            analyticsRepository.findByStreamIdAndType(
                testBedExitAnalytics.stream.id,
                testBedExitAnalytics.type
            )
        }
    }

    private fun prepareTestBedExitAnalytics(): BedExitAnalytics {
        val stream = Stream(url = "TEST_URL", name = TEST_STREAM_NAME)
        return Analytics.forType(AnalyticsType.BedExit, stream) as BedExitAnalytics
    }
}
