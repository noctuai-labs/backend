package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.fieldsIgnoringMatcher
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.eventprocessor.sources.FlareInspectionReportingEventServiceTestSources
import com.noctuai.eventprocessor.sources.FlareInspectionReportingEventServiceTestSources.FlareInspectionReportingEventTestSource
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FlareInspectionReportingServiceTest {
    private val eventProcessor = mockk<EventProcessor<FlareInspectionReportingEventData>>(relaxed = true)
    private val analyticsDetectionSettingsCacheService = mockk<AnalyticsDetectionSettingsCacheService>()

    private val tested = FlareInspectionReportingEventService(
        analyticsDetectionSettingsCacheService = analyticsDetectionSettingsCacheService,
        eventProcessors = listOf(eventProcessor)
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("reportingEventingTestInput")
    fun `should generate correct report after processing`(input: FlareInspectionReportingEventTestSource) {
        // Given
        every {
            analyticsDetectionSettingsCacheService.getAnalyticsDetectionSettings(
                input.streamId,
                AnalyticsType.FlareInspection
            )
        } returns input.analyticsDetectionSettingsCache

        // When
        tested.processPotentialReport(
            streamId = input.streamId,
            streamName = TEST_STREAM_NAME,
            analysedTelemetriesSortedByTimestamp = input.telemetryEntities,
            reportAnalyticsSettings = input.reportingAnalyticsSettingsDTO,
            analyticsType = AnalyticsType.FlareInspection
        )

        // Then
        input.expectedEventsToSend.forEach { expectedEvent ->
            verify(exactly = 1) {
                eventProcessor.processEvent(fieldsIgnoringMatcher(expectedEvent, FlareInspectionReportingEventData::id))
            }
        }
        confirmVerified(eventProcessor)
    }

    private fun reportingEventingTestInput() = FlareInspectionReportingEventServiceTestSources.reportingSource()
}
