package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.between
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.getIntruderDetectionSettings
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.ReportingEventService
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.persistence.model.analytics.Telemetry
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.time.Duration

@Service
class IntruderDetectionReportingService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    private val eventProcessors: List<EventProcessor<IntruderDetectionReportingEventData>>
) : ReportingEventService {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.IntruderDetection)

    override fun processPotentialReport(
        streamId: String,
        streamName: String,
        analysedTelemetriesSortedByTimestamp: List<Telemetry>,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analyticsType: AnalyticsType
    ) {
        val analyticsSettings = analyticsDetectionSettingsCacheService.getIntruderDetectionSettings(streamId)
        val cumulatedEventsOccurrenceTime = calculateCumulatedEventOccurrenceTimeSeconds(
            analysedTelemetries = analysedTelemetriesSortedByTimestamp,
            currentDetectionThreshold = analyticsSettings.intruderDetectionThreshold
        )
        val oldestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.first().timestamp
        val newestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.last().timestamp
        processPotentialEventsSending(
            reportAnalyticsSettings = reportAnalyticsSettings,
            cumulatedEventOccurrenceTime = cumulatedEventsOccurrenceTime,
            streamName = streamName,
            streamId = streamId,
            analysedTimeFrameStart = oldestTelemetryTimestamp,
            analysedTimeFrameEnd = newestTelemetryTimestamp,
            intruderDetectionThreshold = analyticsSettings.intruderDetectionThreshold
        )
    }

    private fun calculateCumulatedEventOccurrenceTimeSeconds(
        analysedTelemetries: List<Telemetry>,
        currentDetectionThreshold: BigDecimal
    ): Duration = analysedTelemetries
        .asSequence()
        .mapNotNull { it.toIntruderDetectionSimpleDataOrNull() }
        .zipWithNext { telemetry, nextTelemetry ->
            calculateIntrusionTimeBetweenTelemetries(
                confidenceThreshold = currentDetectionThreshold,
                firstTelemetry = telemetry,
                followingTelemetry = nextTelemetry
            )
        }.reduce(Duration::plus)

    private fun processPotentialEventsSending(
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        cumulatedEventOccurrenceTime: Duration,
        streamName: String,
        streamId: String,
        intruderDetectionThreshold: BigDecimal,
        analysedTimeFrameStart: OffsetDateTime,
        analysedTimeFrameEnd: OffsetDateTime
    ) {
        if (shouldSendReportingEvent(
                reportAnalyticsSettings = reportAnalyticsSettings,
                actualEventOccurrenceTime = cumulatedEventOccurrenceTime
            )
        ) {
            eventProcessors.forEach {
                it.processEvent(
                    createIntruderDetectionReportingEventData(
                        streamId = streamId,
                        streamName = streamName,
                        cumulatedEventsOccurrenceDuration = cumulatedEventOccurrenceTime,
                        intrusionThreshold = intruderDetectionThreshold,
                        reportAnalyticsSettings = reportAnalyticsSettings,
                        analysedTimeFrameStart = analysedTimeFrameStart,
                        analysedTimeFrameEnd = analysedTimeFrameEnd
                    )
                )
            }
        }
    }

    private fun createIntruderDetectionReportingEventData(
        streamId: String,
        streamName: String,
        cumulatedEventsOccurrenceDuration: Duration,
        intrusionThreshold: BigDecimal,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analysedTimeFrameStart: OffsetDateTime,
        analysedTimeFrameEnd: OffsetDateTime
    ) = IntruderDetectionReportingEventData(
        streamId = streamId,
        streamName = streamName,
        cumulatedTimeEventOccurrence = cumulatedEventsOccurrenceDuration,
        analysisIntervalSeconds = reportAnalyticsSettings.analysisIntervalSeconds,
        analysedTimeFrameStart = analysedTimeFrameStart,
        analysedTimeFrameEnd = analysedTimeFrameEnd,
        currentIntrusionThreshold = intrusionThreshold
    )

    private fun Telemetry.toIntruderDetectionSimpleDataOrNull() =
        telemetryData.analytics.intruderDetection?.let {
            IntruderDetectionTelemetrySimpleData(
                telemetryTimestamp = timestamp,
                highestIntrusionConfidence = it.value.intruders.maxOfOrNull { intruder ->
                    intruder.detectionConfidence
                } ?: 0f
            )
        }

    private fun calculateIntrusionTimeBetweenTelemetries(
        confidenceThreshold: BigDecimal,
        firstTelemetry: IntruderDetectionTelemetrySimpleData,
        followingTelemetry: IntruderDetectionTelemetrySimpleData
    ): Duration = when {
        firstTelemetry.highestIntrusionConfidence >= confidenceThreshold.toFloat() ->
            Duration.between(firstTelemetry.telemetryTimestamp, followingTelemetry.telemetryTimestamp)

        else -> Duration.ZERO
    }

    private data class IntruderDetectionTelemetrySimpleData(
        val telemetryTimestamp: OffsetDateTime,
        val highestIntrusionConfidence: Float
    )
}
