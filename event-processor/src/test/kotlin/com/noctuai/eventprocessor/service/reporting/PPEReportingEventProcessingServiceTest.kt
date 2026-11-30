package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.eventprocessor.model.ppe.PPEReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.PPEReportingEventServiceTestSources
import com.noctuai.eventprocessor.sources.PPEReportingEventServiceTestSources.PPEReportingEventTestResult
import com.noctuai.eventprocessor.sources.PPEReportingEventServiceTestSources.PPEReportingEventTestSource
import io.mockk.MockKVerificationScope
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PPEReportingEventProcessingServiceTest {
    private val eventProcessor: EventProcessor<PPEReportingEventData> = mockk(relaxUnitFun = true)
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService = mockk()

    private val tested = PPEReportingEventService(
        eventProcessors = listOf(eventProcessor),
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService
    )

    @BeforeEach
    fun setUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("ppeReportingEventingTestInput")
    fun `should generate correct report after processing`(input: PPEReportingEventTestSource) {
        // Given
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(
                input.streamId,
                AnalyticsType.PPE
            )
        } returns input.analyticsDetectionSettingsCache

        // When
        tested.processPotentialReport(
            streamId = input.streamId,
            streamName = TEST_STREAM_NAME,
            analysedTelemetriesSortedByTimestamp = input.telemetryEntities,
            reportAnalyticsSettings = input.eventingSettings.reportingSettings,
            analyticsType = AnalyticsType.PPE
        )

        // Then
        input.expectedEventsSent.forEach { expectedEvent ->
            verify(exactly = 1) {
                eventProcessor.processEvent(ppeReportingMatcher(expectedEvent, TEST_STREAM_NAME))
            }
        }
        confirmVerified(eventProcessor)
    }

    private fun MockKVerificationScope.ppeReportingMatcher(
        expectedEvent: PPEReportingEventTestResult,
        streamName: String
    ): PPEReportingEventData = match { arg ->
        arg.streamName == streamName &&
            arg.streamId == expectedEvent.streamId &&
            arg.eventType == expectedEvent.eventType &&
            arg.analysedTimeFrameStart == expectedEvent.analysedTimeFrameStart &&
            arg.analysedTimeFrameEnd == expectedEvent.analysedTimeFrameEnd &&
            arg.cumulatedTimeEventOccurredWithinFrameSeconds == expectedEvent.cumulatedTimeOccurredSeconds.toLong()
    }

    private fun ppeReportingEventingTestInput() = PPEReportingEventServiceTestSources.ppeReportingTestSource()
}
