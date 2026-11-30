package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.NoAssociatedAnalyticsSettingsForStreamException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.config.ReportEventModeConfig
import com.noctuai.eventprocessor.extensions.toDTO
import com.noctuai.eventprocessor.service.ReportingEventStrategyHandler
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.TelemetryRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.seconds

@Service
@Transactional
class ReportingJobOrchestrationService(
    private val telemetryRepository: TelemetryRepository,
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository,
    private val streamRepository: StreamRepository,
    reportEventModeConfig: ReportEventModeConfig,
    private val reportingEventStrategyHandler: ReportingEventStrategyHandler
) {
    private val logger = KotlinLogging.logger { }
    private val supportedAnalytics = enumSetOf(
        AnalyticsType.FireSmoke,
        AnalyticsType.FireSmokeTunnel,
        AnalyticsType.PPE,
        AnalyticsType.FlareInspection,
        AnalyticsType.IntruderDetection
    )

    private val timerScope =
        Executors.newFixedThreadPool(reportEventModeConfig.allocatedProcessingThreads).asCoroutineDispatcher()
            .let { dispatcher -> CoroutineScope(dispatcher + SupervisorJob()) }

    private val currentStreamReportProcessingJobs: ConcurrentHashMap<String, Job> = ConcurrentHashMap()

    @PostConstruct
    fun initializeReportProcessingForExistingStreams() {
        val eventingSettingsWithEnabledReporting =
            analyticsEventingSettingsRepository.findByReportingSettingsEnabledIsTrue()
        val streamIdsWithEnabledReporting = eventingSettingsWithEnabledReporting.map { it.id.streamId }
        val streamsWithEnabledReporting = streamRepository.findAllById(streamIdsWithEnabledReporting)
        logger.info { "Initializing report processing for streams in DB with streamIds $streamIdsWithEnabledReporting" }
        streamsWithEnabledReporting
            .forEach { stream ->
                val associatedEventingSettings =
                    eventingSettingsWithEnabledReporting.findSettingsForStream(stream.id)
                launchReportProcessingJob(
                    stream = stream,
                    analyticsType = associatedEventingSettings.id.analyticsType,
                    reportingSettings = associatedEventingSettings.toDTO().reportingSettings
                )
            }
    }

    fun updateScheduledReportProcessing(
        stream: Stream,
        analyticsType: AnalyticsType,
        reportingSettings: ReportingAnalyticsSettingsDTO,
        hasSettingsChanged: Boolean
    ) {
        if (supportedAnalytics.contains(analyticsType)) {
            val existingProcessingJob = currentStreamReportProcessingJobs[stream.id]
            when (reportingSettings.isEnabled) {
                true -> {
                    if (hasSettingsChanged) {
                        existingProcessingJob?.cancel()
                        launchReportProcessingJob(stream, analyticsType, reportingSettings)
                    }
                }

                false -> existingProcessingJob?.cancel()
            }
        }
    }

    fun cancelScheduledReportProcessing(streamId: String) {
        currentStreamReportProcessingJobs[streamId]?.let {
            it.cancel()
            logger.debug { "Job cancelled for streamId: $streamId" }
        }
        currentStreamReportProcessingJobs.remove(streamId)
    }

    private fun List<AnalyticsEventingSettings>.findSettingsForStream(streamId: String) =
        find { it.id.streamId == streamId }
            ?: throw NoAssociatedAnalyticsSettingsForStreamException(streamId = streamId)

    private fun launchReportProcessingJob(
        stream: Stream,
        analyticsType: AnalyticsType,
        reportingSettings: ReportingAnalyticsSettingsDTO
    ) {
        currentStreamReportProcessingJobs[stream.id] = timerScope.launch {
            processReportNotificationForStream(
                stream = stream,
                analyticsType = analyticsType,
                reportingSettings = reportingSettings
            )
        }
    }

    private suspend fun processReportNotificationForStream(
        stream: Stream,
        analyticsType: AnalyticsType,
        reportingSettings: ReportingAnalyticsSettingsDTO
    ) = coroutineScope {
        while (isActive) {
            val analysisInterval = reportingSettings.analysisIntervalSeconds.seconds
            logger.debug {
                "Next processing of report notification for streamId [${stream.id}] in [$analysisInterval]"
            }
            delay(analysisInterval)
            logger.debug { "Processing report notification for stream with id: ${stream.id}" }
            val analysedTimeFrameStart =
                OffsetDateTime.now().minusSeconds(reportingSettings.analysedTimeFrameSeconds.toLong())
            val analysedTelemetries = telemetryRepository.findByStreamIdAndTimestampAfterOrderByTimestamp(
                streamId = stream.id,
                timestamp = analysedTimeFrameStart
            )
            if (analysedTelemetries.isNotEmpty()) {
                reportingEventStrategyHandler.strategyFor(analyticsType).processPotentialReport(
                    streamId = stream.id,
                    streamName = stream.name,
                    analysedTelemetriesSortedByTimestamp = analysedTelemetries,
                    reportAnalyticsSettings = reportingSettings,
                    analyticsType = analyticsType
                )
            }
        }
    }

    @PreDestroy
    private fun cleanUp() {
        timerScope.cancel()
    }
}
