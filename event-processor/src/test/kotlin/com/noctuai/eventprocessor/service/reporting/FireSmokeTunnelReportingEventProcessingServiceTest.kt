package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.FireSmokeReportingEventServiceTestSources
import com.noctuai.eventprocessor.sources.FireSmokeReportingEventServiceTestSources.FireSmokeReportingEventTestResult
import com.noctuai.eventprocessor.sources.FireSmokeReportingEventServiceTestSources.FireSmokeReportingEventTestSource
import io.mockk.MockKVerificationScope
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FireSmokeTunnelReportingEventProcessingServiceTest {
    private val eventProcessor: EventProcessor<FireSmokeReportingEventData> = mockk(relaxUnitFun = true)
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService = mockk()

    private val tested = FireSmokeReportingService(
        eventProcessors = listOf(eventProcessor),
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService
    )

    @BeforeEach
    fun setUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("reportingEventingTestInput")
    fun `should generate correct report after processing`(input: FireSmokeReportingEventTestSource) {
        // Given
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(
                input.streamId,
                input.analyticsType
            )
        } returns input.analyticsDetectionSettingsCache

        // When
        tested.processPotentialReport(
            streamId = input.streamId,
            streamName = TEST_STREAM_NAME,
            analysedTelemetriesSortedByTimestamp = input.telemetryEntities,
            reportAnalyticsSettings = input.analyticsEventingSettingsDTO.reportingSettings,
            analyticsType = input.analyticsType
        )

        // Then
        input.expectedEventsSent.forEach { expectedEvent ->
            verify(exactly = 1) {
                eventProcessor.processEvent(fireSmokeTunnelReportingMatcher(expectedEvent, TEST_STREAM_NAME))
            }
        }
    }

    private fun MockKVerificationScope.fireSmokeTunnelReportingMatcher(
        expectedEvent: FireSmokeReportingEventTestResult,
        streamName: String
    ): FireSmokeReportingEventData = match { arg ->
        arg.streamName == streamName &&
            arg.streamId == expectedEvent.streamId &&
            arg.eventType == expectedEvent.eventType &&
            arg.analysedTimeFrameEnd == expectedEvent.analysedTimeFrameEnd &&
            arg.analysedTimeFrameStart == expectedEvent.analysedTimeFrameStart &&
            arg.cumulatedTimeEventOccurredWithinFrameSeconds == expectedEvent.cumulatedTimeOccurredSeconds.toLong()
    }

    private fun reportingEventingTestInput() = FireSmokeReportingEventServiceTestSources.fireTunnelReportingTestSource()
}
