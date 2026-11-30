package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionZoneValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.between
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.getFireBasedSettings
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionReportingEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.ReportingEventService
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.persistence.model.analytics.Telemetry
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import kotlin.time.Duration

@Service
class FlareInspectionReportingEventService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    private val eventProcessors: List<EventProcessor<FlareInspectionReportingEventData>>
) : ReportingEventService {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FlareInspection)

    override fun processPotentialReport(
        streamId: String,
        streamName: String,
        analysedTelemetriesSortedByTimestamp: List<Telemetry>,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analyticsType: AnalyticsType
    ) {
        val detectionSettings = analyticsDetectionSettingsCacheService.getFireBasedSettings(
            streamId = streamId,
            analyticsType = AnalyticsType.FlareInspection
        )
        val oldestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.first().timestamp
        val newestTelemetryTimestamp = analysedTelemetriesSortedByTimestamp.last().timestamp
        val groupedFlareInspectionValues = analysedTelemetriesSortedByTimestamp.asSequence()
            .mapNotNull { it.toFlareInspectionTelemetryOrNull() }
            .groupByZoneId()

        groupedFlareInspectionValues
            .associate {
                it.zoneId to FlareInspectionTimeFrameAnalysisResult(
                    flareInspectionStateDurations = it.calculateSummedStateDurations(detectionSettings),
                    analysedTimeFrameStart = oldestTelemetryTimestamp,
                    analysedTimeFrameEnd = newestTelemetryTimestamp
                )
            }
            .forEach { (zoneId, analysisTimeFrameResult) ->
                processCalculationResults(
                    streamId = streamId,
                    zoneId = zoneId,
                    analysisTimeFrameResult = analysisTimeFrameResult,
                    reportAnalyticsSettings = reportAnalyticsSettings,
                    detectionSettings = detectionSettings
                )
            }
    }

    private fun GroupedFlareInspectionZoneValues.calculateSummedStateDurations(detectionSettings: FireBasedAnalyticsDetectionSettingsCache) =
        values.asSequence()
            .zipWithNext { telemetry, followingTelemetry ->
                calculateStateDurationsBetweenTelemetries(
                    telemetry = telemetry,
                    followingTelemetry = followingTelemetry,
                    detectionSettings = detectionSettings
                )
            }.reduce { first, second -> first + second }

    private fun processCalculationResults(
        streamId: String,
        zoneId: String,
        analysisTimeFrameResult: FlareInspectionTimeFrameAnalysisResult,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        detectionSettings: FireBasedAnalyticsDetectionSettingsCache
    ) {
        fun processStateResult(totalDuration: Duration, eventType: FlareInspectionEventType) {
            if (shouldSendReportingEvent(reportAnalyticsSettings, totalDuration)) {
                val event = FlareInspectionReportingEventData(
                    streamId = streamId,
                    zoneId = zoneId,
                    eventType = eventType,
                    cumulatedTimeEventOccurrence = totalDuration,
                    currentFireThreshold = detectionSettings.fireThreshold,
                    currentSmokeThreshold = detectionSettings.smokeThreshold,
                    analysisIntervalSeconds = reportAnalyticsSettings.analysisIntervalSeconds,
                    analysedTimeFrameStart = analysisTimeFrameResult.analysedTimeFrameStart,
                    analysedTimeFrameEnd = analysisTimeFrameResult.analysedTimeFrameEnd
                )
                eventProcessors.forEach { it.processEvent(event) }
            }
        }
        processStateResult(
            analysisTimeFrameResult.flareInspectionStateDurations.fireNotDetectedDuration,
            FlareInspectionEventType.FIRE_NOT_DETECTED
        )
        processStateResult(
            analysisTimeFrameResult.flareInspectionStateDurations.smokeDetectedDuration,
            FlareInspectionEventType.SMOKE_DETECTED
        )
    }

    private fun calculateStateDurationsBetweenTelemetries(
        telemetry: FlareInspectionZoneValue,
        followingTelemetry: FlareInspectionZoneValue,
        detectionSettings: FireBasedAnalyticsDetectionSettingsCache
    ): FlareInspectionStateDurations {
        val isGapBetweenTelemetries =
            followingTelemetry.telemetryProcessingIndex - telemetry.telemetryProcessingIndex != 1
        if (isGapBetweenTelemetries) return FlareInspectionStateDurations.Zero
        val isSmokeDetected = telemetry.value.smoke.confidence >= detectionSettings.smokeThreshold.toFloat()
        val isFireNotDetected = telemetry.value.fire.confidence < detectionSettings.fireThreshold.toFloat()
        val durationBetweenTelemetries = Duration.between(telemetry.timestamp, followingTelemetry.timestamp)

        return FlareInspectionStateDurations(
            smokeDetectedDuration = if (isSmokeDetected) durationBetweenTelemetries else Duration.ZERO,
            fireNotDetectedDuration = if (isFireNotDetected) durationBetweenTelemetries else Duration.ZERO
        )
    }

    private fun Telemetry.toFlareInspectionTelemetryOrNull() =
        telemetryData.analytics.flareInspection?.value?.monitoringZones
            ?.let { FlareInspectionTelemetry(streamId = streamId, timestamp = timestamp, monitoringZones = it) }

    private fun Sequence<FlareInspectionTelemetry>.groupByZoneId(): List<GroupedFlareInspectionZoneValues> {
        val flareInspectionValuesPerZone = mutableMapOf<String, MutableList<FlareInspectionZoneValue>>()
        this.forEachIndexed { telemetryIndex, telemetry ->
            telemetry.monitoringZones.forEach { (zoneId, flareInspectionValue) ->
                flareInspectionValuesPerZone.getOrPut(zoneId) { mutableListOf() } += FlareInspectionZoneValue(
                    timestamp = telemetry.timestamp,
                    value = flareInspectionValue,
                    telemetryProcessingIndex = telemetryIndex
                )
            }
        }
        return flareInspectionValuesPerZone.map { (zoneId, values) ->
            GroupedFlareInspectionZoneValues(
                zoneId = zoneId,
                values = values
            )
        }
    }

    private data class GroupedFlareInspectionZoneValues(
        val zoneId: String,
        val values: List<FlareInspectionZoneValue>
    )

    private data class FlareInspectionZoneValue(
        val timestamp: OffsetDateTime,
        val value: TelemetryFlareInspectionZoneValueDTO,
        val telemetryProcessingIndex: Int
    )

    private data class FlareInspectionTimeFrameAnalysisResult(
        val flareInspectionStateDurations: FlareInspectionStateDurations,
        val analysedTimeFrameStart: OffsetDateTime,
        val analysedTimeFrameEnd: OffsetDateTime
    )

    private data class FlareInspectionStateDurations(
        val smokeDetectedDuration: Duration,
        val fireNotDetectedDuration: Duration
    ) {
        operator fun plus(other: FlareInspectionStateDurations) = FlareInspectionStateDurations(
            smokeDetectedDuration = smokeDetectedDuration + other.smokeDetectedDuration,
            fireNotDetectedDuration = fireNotDetectedDuration + other.fireNotDetectedDuration
        )

        companion object {
            val Zero = FlareInspectionStateDurations(Duration.ZERO, Duration.ZERO)
        }
    }
}
