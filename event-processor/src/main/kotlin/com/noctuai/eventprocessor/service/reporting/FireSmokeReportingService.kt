package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.TelemetryAnalyticsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.between
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.getFireBasedSettings
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeReportingEventData
import com.noctuai.eventprocessor.model.firesmoke.toPlainEventType
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.ReportingEventService
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.persistence.model.analytics.Telemetry
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.time.Duration

@Service
class FireSmokeReportingService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    private val eventProcessors: List<EventProcessor<FireSmokeReportingEventData>>
) : ReportingEventService {
    override val supportedAnalytics: Set<AnalyticsType> =
        enumSetOf(AnalyticsType.FireSmokeTunnel, AnalyticsType.FireSmoke)

    override fun processPotentialReport(
        streamId: String,
        streamName: String,
        analysedTelemetriesSortedByTimestamp: List<Telemetry>,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analyticsType: AnalyticsType
    ) {
        val currentThresholds = analyticsDetectionSettingsCacheService.getFireBasedSettings(
            streamId,
            analyticsType
        )

        val cumulatedEventsOccurrenceTime = calculateCumulatedEventOccurrenceTimeSeconds(
            analysedTelemetriesSortedByTimestamp,
            currentThresholds,
            analyticsType
        )
        val oldestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.first().timestamp
        val newestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.last().timestamp
        processPotentialEventsSending(
            reportAnalyticsSettings = reportAnalyticsSettings,
            cumulatedEventsOccurrenceTime = cumulatedEventsOccurrenceTime,
            streamName = streamName,
            streamId = streamId,
            thresholdsCache = currentThresholds,
            analyticsType = analyticsType,
            analysedTimeFrameStart = oldestTelemetryTimestamp,
            analysedTimeFrameEnd = newestTelemetryTimestamp
        )
    }

    private fun calculateCumulatedEventOccurrenceTimeSeconds(
        analysedTelemetries: List<Telemetry>,
        fireSmokeTunnelAnalyticsDetectionSettings: FireBasedAnalyticsDetectionSettingsCache,
        analyticsType: AnalyticsType
    ): FireOccurrenceCalculationResult {
        var fireDetectedTime = Duration.ZERO
        var smokeDetectedTime = Duration.ZERO

        analysedTelemetries
            .asSequence()
            .mapNotNull { it.telemetryData.analytics.toFireSmokeTunnelTelemetryDataOrNull(it.timestamp, analyticsType) }
            .zipWithNext()
            .forEach { (telemetry, nextTelemetry) ->
                fireDetectedTime += calculateEventOccurrenceTimeUsingNumericalIntegration(
                    fireSmokeTunnelAnalyticsDetectionSettings.fireThreshold,
                    telemetry.fireSmokeTelemetry.value.fireConfidence,
                    telemetry.telemetryTimestamp,
                    nextTelemetry.telemetryTimestamp
                )
                smokeDetectedTime += calculateEventOccurrenceTimeUsingNumericalIntegration(
                    fireSmokeTunnelAnalyticsDetectionSettings.smokeThreshold,
                    telemetry.fireSmokeTelemetry.value.smokeConfidence,
                    telemetry.telemetryTimestamp,
                    nextTelemetry.telemetryTimestamp
                )
            }
        return FireOccurrenceCalculationResult(fireDetectedTime, smokeDetectedTime)
    }

    private fun processPotentialEventsSending(
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        cumulatedEventsOccurrenceTime: FireOccurrenceCalculationResult,
        streamName: String,
        streamId: String,
        thresholdsCache: FireBasedAnalyticsDetectionSettingsCache,
        analyticsType: AnalyticsType,
        analysedTimeFrameStart: OffsetDateTime,
        analysedTimeFrameEnd: OffsetDateTime
    ) {
        val eventTypes = when (analyticsType) {
            AnalyticsType.FireSmoke -> listOf(FireSmokeEventType.FIRE, FireSmokeEventType.SMOKE)
            else -> listOf(FireSmokeEventType.FIRE_TUNNEL, FireSmokeEventType.SMOKE_TUNNEL)
        }
        eventTypes.forEach { type ->
            val cumulatedDuration = cumulatedEventsOccurrenceTime.getDurationForType(type)
            if (shouldSendReportingEvent(
                    reportAnalyticsSettings = reportAnalyticsSettings,
                    actualEventOccurrenceTime = cumulatedDuration
                )
            ) {
                eventProcessors.forEach {
                    it.processEvent(
                        createFireSmokeReportingEventData(
                            streamId = streamId,
                            streamName = streamName,
                            type = type,
                            cumulatedEventsOccurrenceDuration = cumulatedDuration,
                            thresholdsCache = thresholdsCache,
                            reportAnalyticsSettings = reportAnalyticsSettings,
                            analysedTimeFrameStart = analysedTimeFrameStart,
                            analysedTimeFrameEnd = analysedTimeFrameEnd
                        )
                    )
                }
            }
        }
    }

    private fun createFireSmokeReportingEventData(
        streamId: String,
        streamName: String,
        type: FireSmokeEventType,
        cumulatedEventsOccurrenceDuration: Duration,
        thresholdsCache: FireBasedAnalyticsDetectionSettingsCache,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analysedTimeFrameStart: OffsetDateTime,
        analysedTimeFrameEnd: OffsetDateTime
    ) = FireSmokeReportingEventData(
        streamId = streamId,
        streamName = streamName,
        eventType = type.toPlainEventType(),
        cumulatedTimeEventOccurredWithinFrameSeconds = cumulatedEventsOccurrenceDuration.inWholeSeconds,
        currentFireThreshold = thresholdsCache.fireThreshold,
        currentSmokeThreshold = thresholdsCache.smokeThreshold,
        analysisIntervalSeconds = reportAnalyticsSettings.analysisIntervalSeconds,
        analysedTimeFrameStart = analysedTimeFrameStart,
        analysedTimeFrameEnd = analysedTimeFrameEnd
    )

    private fun FireOccurrenceCalculationResult.getDurationForType(type: FireSmokeEventType) = when (type) {
        FireSmokeEventType.FIRE, FireSmokeEventType.FIRE_TUNNEL -> fireOccurrenceTime
        FireSmokeEventType.SMOKE, FireSmokeEventType.SMOKE_TUNNEL -> smokeOccurrenceTime
    }

    private data class FireOccurrenceCalculationResult(
        val fireOccurrenceTime: Duration,
        val smokeOccurrenceTime: Duration
    )

    private data class FireSmokeTelemetryData(
        val fireSmokeTelemetry: TelemetryFireSmokeAnalyticsDTO,
        val telemetryTimestamp: OffsetDateTime
    )

    private fun TelemetryAnalyticsDTO.toFireSmokeTunnelTelemetryDataOrNull(
        timestamp: OffsetDateTime,
        analyticsType: AnalyticsType
    ): FireSmokeTelemetryData? {
        val fireTelemetryData = if (analyticsType == AnalyticsType.FireSmokeTunnel) fireSmokeTunnel else fireSmoke
        return fireTelemetryData?.let {
            FireSmokeTelemetryData(
                fireSmokeTelemetry = it,
                telemetryTimestamp = timestamp
            )
        }
    }

    private fun calculateEventOccurrenceTimeUsingNumericalIntegration(
        confidenceThreshold: BigDecimal,
        confidence: Float,
        currentTelemetryTimestamp: OffsetDateTime,
        nextTelemetryTimestamp: OffsetDateTime
    ): Duration = when {
        confidence >= confidenceThreshold.toFloat() ->
            Duration.between(currentTelemetryTimestamp, nextTelemetryTimestamp)

        else -> Duration.ZERO
    }
}
