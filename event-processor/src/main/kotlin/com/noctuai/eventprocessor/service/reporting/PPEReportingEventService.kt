package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEAnalyticsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.EventType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.between
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.getPPEDetectionSettings
import com.noctuai.eventprocessor.model.PPEAnalyticsAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.ppe.PPEReportingEventData
import com.noctuai.eventprocessor.service.EventProcessor
import com.noctuai.eventprocessor.service.ReportingEventService
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.persistence.model.analytics.Telemetry
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.time.Duration

@Service
class PPEReportingEventService(
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    private val eventProcessors: List<EventProcessor<PPEReportingEventData>>
) : ReportingEventService {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.PPE)

    override fun processPotentialReport(
        streamId: String,
        streamName: String,
        analysedTelemetriesSortedByTimestamp: List<Telemetry>,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analyticsType: AnalyticsType
    ) {
        val currentDetectionSettings = analyticsDetectionSettingsCacheService.getPPEDetectionSettings(streamId)
        val cumulatedEventsOccurrenceTime = calculatePPECumulatedEventOccurrenceTimeSeconds(
            analysedTelemetriesSortedByTimestamp,
            currentDetectionSettings
        )
        processPotentialEventsSending(
            reportAnalyticsSettings = reportAnalyticsSettings,
            cumulatedOccurrenceTime = cumulatedEventsOccurrenceTime,
            streamName = streamName,
            streamId = streamId,
            thresholdsCache = currentDetectionSettings
        )
    }

    private fun calculatePPECumulatedEventOccurrenceTimeSeconds(
        analysedTelemetries: List<Telemetry>,
        ppeAnalyticsDetectionSettings: PPEAnalyticsAnalyticsDetectionSettingsCache
    ): PPETotalOccurrenceCalculationResult {
        var cumulatedMissingVestDetectedTime = Duration.ZERO
        var cumulatedMissingHelmetDetectedTime = Duration.ZERO
        analysedTelemetries
            .asSequence()
            .mapNotNull { it.telemetryData.analytics.ppe?.toPPETelemetryData(it.timestamp) }
            .zipWithNext()
            .forEach { (telemetry, nextTelemetry) ->
                val occurrenceTimeForTelemetries =
                    calculateTimeToAddForTelemetry(telemetry, nextTelemetry, ppeAnalyticsDetectionSettings)
                cumulatedMissingVestDetectedTime += occurrenceTimeForTelemetries.missingVestOccurrenceTime
                cumulatedMissingHelmetDetectedTime += occurrenceTimeForTelemetries.missingHatOccurrenceTime
            }
        return PPETotalOccurrenceCalculationResult(
            oldestTelemetryDate = analysedTelemetries.first().timestamp,
            newestTelemetryDate = analysedTelemetries.last().timestamp,
            missingVestOccurrenceTime = cumulatedMissingVestDetectedTime,
            missingHatOccurrenceTime = cumulatedMissingHelmetDetectedTime
        )
    }

    private fun calculateTimeToAddForTelemetry(
        firstTelemetry: PPETelemetryData,
        followingTelemetry: PPETelemetryData,
        ppeAnalyticsDetectionSettings: PPEAnalyticsAnalyticsDetectionSettingsCache
    ): PPEOccurrenceCalculationResult {
        val isAnyVestMissing = firstTelemetry.ppeTelemetryDTO.value.people.any {
            it.vest.detectionConfidence < ppeAnalyticsDetectionSettings.vestThreshold.toFloat() &&
                it.isPersonConfidenceSufficient(ppeAnalyticsDetectionSettings.personThreshold) &&
                ppeAnalyticsDetectionSettings.trackedItems.contains(PPETrackedItem.VEST)
        }
        val isAnyHatMissing = firstTelemetry.ppeTelemetryDTO.value.people.any {
            it.hardHat.detectionConfidence < ppeAnalyticsDetectionSettings.hatThreshold.toFloat() &&
                it.isPersonConfidenceSufficient(ppeAnalyticsDetectionSettings.personThreshold) &&
                ppeAnalyticsDetectionSettings.trackedItems.contains(PPETrackedItem.HARD_HAT)
        }
        val timePassedBetweenTelemetries =
            Duration.between(firstTelemetry.telemetryTimestamp, followingTelemetry.telemetryTimestamp)
        return PPEOccurrenceCalculationResult(
            missingVestOccurrenceTime = if (isAnyVestMissing) timePassedBetweenTelemetries else Duration.ZERO,
            missingHatOccurrenceTime = if (isAnyHatMissing) timePassedBetweenTelemetries else Duration.ZERO
        )
    }

    private fun processPotentialEventsSending(
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        cumulatedOccurrenceTime: PPETotalOccurrenceCalculationResult,
        streamName: String,
        streamId: String,
        thresholdsCache: PPEAnalyticsAnalyticsDetectionSettingsCache
    ) {
        PPETrackedItem.entries.forEach { item ->
            if (shouldSendReportingEvent(
                    reportAnalyticsSettings = reportAnalyticsSettings,
                    actualEventOccurrenceTime = cumulatedOccurrenceTime.getDurationForItem(item)
                )
            ) {
                eventProcessors.forEach {
                    val eventData = createPPEReportingEventData(
                        streamId = streamId,
                        streamName = streamName,
                        ppeTrackedItem = item,
                        cumulatedOccurrenceTime = cumulatedOccurrenceTime,
                        thresholdsCache = thresholdsCache,
                        reportAnalyticsSettings = reportAnalyticsSettings
                    )
                    it.processEvent(eventData)
                }
            }
        }
    }

    private fun createPPEReportingEventData(
        streamId: String,
        streamName: String,
        ppeTrackedItem: PPETrackedItem,
        cumulatedOccurrenceTime: PPETotalOccurrenceCalculationResult,
        thresholdsCache: PPEAnalyticsAnalyticsDetectionSettingsCache,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO
    ): PPEReportingEventData = PPEReportingEventData(
        streamId = streamId,
        streamName = streamName,
        eventType = ppeTrackedItem.toCorrespondingEventType(),
        cumulatedTimeEventOccurredWithinFrameSeconds = cumulatedOccurrenceTime.getDurationForItem(ppeTrackedItem).inWholeSeconds,
        currentHatThreshold = thresholdsCache.hatThreshold,
        currentVestThreshold = thresholdsCache.vestThreshold,
        currentPersonThreshold = thresholdsCache.personThreshold,
        analysisIntervalSeconds = reportAnalyticsSettings.analysisIntervalSeconds,
        analysedTimeFrameStart = cumulatedOccurrenceTime.oldestTelemetryDate,
        analysedTimeFrameEnd = cumulatedOccurrenceTime.newestTelemetryDate
    )

    private fun PPETotalOccurrenceCalculationResult.getDurationForItem(item: PPETrackedItem) = when (item) {
        PPETrackedItem.VEST -> missingVestOccurrenceTime
        PPETrackedItem.HARD_HAT -> missingHatOccurrenceTime
    }

    private fun PPETrackedItem.toCorrespondingEventType() = when (this) {
        PPETrackedItem.VEST -> EventType.MISSING_VEST
        PPETrackedItem.HARD_HAT -> EventType.MISSING_HARD_HAT
    }

    private fun TelemetryPPEPersonDTO.isPersonConfidenceSufficient(personDetectionThreshold: BigDecimal) =
        detectionConfidence.toBigDecimal() >= personDetectionThreshold

    private data class PPETelemetryData(
        val ppeTelemetryDTO: TelemetryPPEAnalyticsDTO,
        val telemetryTimestamp: OffsetDateTime
    )

    private fun TelemetryPPEAnalyticsDTO.toPPETelemetryData(timestamp: OffsetDateTime) = PPETelemetryData(
        ppeTelemetryDTO = this,
        telemetryTimestamp = timestamp
    )

    private data class PPEOccurrenceCalculationResult(
        val missingVestOccurrenceTime: Duration,
        val missingHatOccurrenceTime: Duration
    )

    private data class PPETotalOccurrenceCalculationResult(
        val oldestTelemetryDate: OffsetDateTime,
        val newestTelemetryDate: OffsetDateTime,
        val missingVestOccurrenceTime: Duration,
        val missingHatOccurrenceTime: Duration
    )
}
