package com.noctuai.eventprocessor.service

import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.collection.TEST_STREAM_URL
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.AnalyticsDetectionSettingsCacheServiceTestSources
import com.noctuai.eventprocessor.sources.AnalyticsDetectionSettingsCacheServiceTestSources.AnalyticsDetectionSettingsCacheTestInput
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.repository.AnalyticsRepository
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AnalyticsEventingSettingsCacheServiceTest {
    private val analyticsRepository: AnalyticsRepository = mockk()

    private val tested = AnalyticsDetectionSettingsCacheService(analyticsRepository)

    @ParameterizedTest
    @MethodSource("analyticsDetectionSettingsTestInput")
    fun `should perform update of analytics detection settings cache and then get correct value`(
        input: AnalyticsDetectionSettingsCacheTestInput
    ) {
        // Given
        val stream = Stream(name = TEST_STREAM_NAME, url = TEST_STREAM_URL)
        val streamId = stream.id
        val analytics = Analytics.forType(input.analyticsType, stream)

        // When
        tested.updateCachedSettings(analytics, streamId)

        val result = tested.getAnalyticsDetectionSettings(streamId, input.analyticsType)

        // Then
        assertThat(input.expectedAnalyticsDetectionSettingsCache).isEqualTo(result)
    }

    private fun analyticsDetectionSettingsTestInput() =
        AnalyticsDetectionSettingsCacheServiceTestSources.analyticsDetectionSettingsTestInput()
}
