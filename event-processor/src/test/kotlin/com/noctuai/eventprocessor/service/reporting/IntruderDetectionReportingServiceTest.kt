package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.fieldsIgnoringMatcher
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.IntruderDetectionReportingTestSources
import com.noctuai.eventprocessor.sources.IntruderDetectionReportingTestSources.IntruderDetectionReportingSource
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IntruderDetectionReportingServiceTest {
    private val eventProcessor = mockk<EventProcessor<IntruderDetectionReportingEventData>>(relaxUnitFun = true)
    private val analyticsDetectionSettingsCacheService = mockk<AnalyticsDetectionSettingsCacheService>()

    private val tested = IntruderDetectionReportingService(
        eventProcessors = listOf(eventProcessor),
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("reportingSource")
    fun `should generate correct report after processing`(input: IntruderDetectionReportingSource) {
        // Given
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(
                input.streamId,
                AnalyticsType.IntruderDetection
            )
        } returns input.detectionSettings

        // When
        tested.processPotentialReport(
            streamId = input.streamId,
            streamName = input.streamName,
            analysedTelemetriesSortedByTimestamp = input.telemetryEntities,
            reportAnalyticsSettings = input.eventingSettings.reportingSettings,
            analyticsType = AnalyticsType.IntruderDetection
        )

        // Then
        if (input.expectedSentEvent == null) {
            verify { eventProcessor wasNot called }
        } else {
            verify {
                eventProcessor.processEvent(
                    fieldsIgnoringMatcher(
                        input.expectedSentEvent,
                        IntruderDetectionReportingEventData::id
                    )
                )
            }
        }
    }

    private fun reportingSource() = IntruderDetectionReportingTestSources.source()
}
