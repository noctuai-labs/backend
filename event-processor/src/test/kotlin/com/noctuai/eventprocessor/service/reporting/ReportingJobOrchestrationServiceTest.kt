package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.collection.TEST_STREAM_URL
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.config.ReportEventModeConfig
import com.noctuai.eventprocessor.config.ReportingHousekeepingProperties
import com.noctuai.eventprocessor.config.ReportingPersistenceProperties
import com.noctuai.eventprocessor.service.ReportingEventService
import com.noctuai.eventprocessor.service.ReportingEventStrategyHandler
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.generators.TelemetryProvider
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.Telemetry
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.model.analytics.settings.ReportEventingAnalyticsSettings
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.TelemetryRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

class ReportingJobOrchestrationServiceTest {
    private val reportEventModeConfig: ReportEventModeConfig = ReportEventModeConfig(
        maxAnalysedTimeFrameSizeSeconds = 10800,
        allocatedProcessingThreads = 20,
        housekeeping = ReportingHousekeepingProperties(1000),
        persistence = ReportingPersistenceProperties(100)
    )
    private val telemetryRepository: TelemetryRepository = mockk()
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository = mockk()
    private val streamRepository: StreamRepository = mockk()
    private val reportingEventStrategyHandler = mockk<ReportingEventStrategyHandler>(relaxed = true)
    private val mockedAvailableAnalytics = enumSetOf(AnalyticsType.FireSmokeTunnel, AnalyticsType.PPE)

    private val tested = ReportingJobOrchestrationService(
        reportEventModeConfig = reportEventModeConfig,
        analyticsEventingSettingsRepository = analyticsEventingSettingsRepository,
        telemetryRepository = telemetryRepository,
        streamRepository = streamRepository,
        reportingEventStrategyHandler = reportingEventStrategyHandler
    )

    @Test
    fun `should update scheduled report processing`() {
        // Given
        val stream = Stream(name = TEST_STREAM_NAME, url = TEST_STREAM_URL)
            .apply { this.analytics.add(Analytics.forType(AnalyticsType.FireSmokeTunnel, this)) }
        val streamId = stream.id
        val testTelemetryList = listOf(prepareSampleTestTelemetry())

        every {
            telemetryRepository.findByStreamIdAndTimestampAfterOrderByTimestamp(
                streamId,
                any()
            )
        } returns testTelemetryList

        val testEventingSettings =
            createSampleEventingSettingsDTO(analysisIntervalSeconds = 1, reportingEnabled = true)
        val reportingServiceMocks = getReportingServicesMocks()

        // When
        tested.updateScheduledReportProcessing(
            stream = stream,
            analyticsType = AnalyticsType.FireSmokeTunnel,
            reportingSettings = testEventingSettings.reportingSettings,
            hasSettingsChanged = true
        )

        // Then
        verify(exactly = 1, timeout = 1500) {
            reportingServiceMocks[AnalyticsType.FireSmokeTunnel]!!.processPotentialReport(
                streamId = streamId,
                streamName = TEST_STREAM_NAME,
                analysedTelemetriesSortedByTimestamp = testTelemetryList,
                reportAnalyticsSettings = testEventingSettings.reportingSettings,
                analyticsType = AnalyticsType.FireSmokeTunnel
            )
        }
    }

    @Test
    fun `should successfully delegate initialize report processing for streams`() {
        // Given
        val mockedStream1 = prepareTestStream(AnalyticsType.FireSmokeTunnel)
        val mockedStream2 = prepareTestStream(AnalyticsType.PPE)
        val streamId1 = mockedStream1.id
        val streamId2 = mockedStream2.id
        val analyticsSettingsList = listOf(
            prepareTestAnalyticsSettingsEntity(streamId1),
            prepareTestAnalyticsSettingsEntity(streamId2, AnalyticsType.PPE)
        )

        every {
            analyticsEventingSettingsRepository.findByReportingSettingsEnabledIsTrue()
        } returns analyticsSettingsList
        every {
            streamRepository.findAllById(listOf(streamId1, streamId2))
        } returns listOf(mockedStream1, mockedStream2)
        val testTelemetryList = listOf(prepareSampleTestTelemetry())

        every {
            telemetryRepository.findByStreamIdAndTimestampAfterOrderByTimestamp(
                any(),
                any()
            )
        } returns testTelemetryList
        val reportingServicesMocks = getReportingServicesMocks()

        val expectedReportingSettingsDTO = ReportingAnalyticsSettingsDTO(
            isEnabled = true,
            analysedTimeFrameSeconds = 300,
            cumulativeEventOccurrenceTime = BigDecimal("0.5"),
            analysisIntervalSeconds = 1
        )
        // When
        tested.initializeReportProcessingForExistingStreams()

        // Then
        verify(exactly = 1, timeout = 1500) {
            reportingServicesMocks[AnalyticsType.FireSmokeTunnel]!!.processPotentialReport(
                streamId = streamId1,
                streamName = TEST_STREAM_NAME,
                analysedTelemetriesSortedByTimestamp = testTelemetryList,
                reportAnalyticsSettings = expectedReportingSettingsDTO,
                analyticsType = AnalyticsType.FireSmokeTunnel
            )
        }

        verify(exactly = 1, timeout = 1500) {
            reportingServicesMocks[AnalyticsType.PPE]!!.processPotentialReport(
                streamId = streamId2,
                streamName = TEST_STREAM_NAME,
                analysedTelemetriesSortedByTimestamp = testTelemetryList,
                reportAnalyticsSettings = expectedReportingSettingsDTO,
                analyticsType = AnalyticsType.PPE
            )
        }
    }

    private fun prepareSampleTestTelemetry(): Telemetry {
        val streamId = UUID.randomUUID().toString()
        return Telemetry(
            streamId = streamId,
            timestamp = OffsetDateTime.now(),
            telemetryData = TelemetryProvider.generateTelemetryDTO(streamId = streamId)
        )
    }

    private fun prepareTestAnalyticsSettingsEntity(
        streamId: String,
        analyticsType: AnalyticsType = AnalyticsType.FireSmokeTunnel
    ) = AnalyticsEventingSettings(
        id = AnalyticsEventingSettingsId(
            streamId = streamId,
            analyticsType = analyticsType
        ),
        reportingSettings = ReportEventingAnalyticsSettings(
            enabled = true,
            analysisIntervalSeconds = 1
        )
    )

    private fun prepareTestStream(analyticsType: AnalyticsType, analyticsEnabled: Boolean = true) =
        Stream(name = TEST_STREAM_NAME, url = TEST_STREAM_URL)
            .apply {
                this.analytics.add(
                    Analytics.forType(analyticsType, this).apply { enabled = analyticsEnabled }
                )
            }

    private fun getReportingServicesMocks() = mockedAvailableAnalytics.associateWith { analyticsType ->
        mockk<ReportingEventService>(relaxUnitFun = true).also {
            every { reportingEventStrategyHandler.strategyFor(analyticsType) } returns it
        }
    }
}
