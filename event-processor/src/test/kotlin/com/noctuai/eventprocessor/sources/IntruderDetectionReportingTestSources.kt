package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.then
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.collection.createIntruderDetectionTelemetries
import com.noctuai.eventprocessor.extensions.toEntity
import com.noctuai.eventprocessor.model.IntruderDetectionSettingsCache
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionReportingEventData
import com.noctuai.persistence.model.analytics.Telemetry
import org.apache.commons.lang3.RandomStringUtils
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.math.BigDecimal
import java.util.UUID
import kotlin.math.ceil
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.times

object IntruderDetectionReportingTestSources {

    fun source(): List<Named<IntruderDetectionReportingSource>> = listOf(
        eventNotSentDueToActivityJustBelowThreshold(),
        eventNotSentDueToActivityStronglyBelowThreshold(),
        eventSentForActivityRightAtThreshold(),
        eventSentForActivitySlightlyAboveThreshold(),
        eventSentForActivityStronglyAboveThreshold()
    )

    private fun eventNotSentDueToActivityJustBelowThreshold(): Named<IntruderDetectionReportingSource> {
        val describedSource = getDescribedSource { thresholdTelemetriesCount -> thresholdTelemetriesCount - 1 }
        return named(
            "Event not sent," +
                " time frame: ${describedSource.analysedTimeFrame}" +
                " time between telemetries: ${describedSource.timeBetweenTelemetries}," +
                " slightly not enough telemetries (${describedSource.thresholdTelemetriesCount}/${describedSource.thresholdNumberOfTelemetries})" +
                " with confidence above threshold: ${describedSource.source.detectionSettings.intruderDetectionThreshold}",
            describedSource.source
        )
    }

    private fun eventNotSentDueToActivityStronglyBelowThreshold(): Named<IntruderDetectionReportingSource> {
        val describedSource =
            getDescribedSource { thresholdTelemetriesCount -> (thresholdTelemetriesCount * 0.3).toInt() }
        return named(
            "Event not sent," +
                " time frame: ${describedSource.analysedTimeFrame}" +
                " time between telemetries: ${describedSource.timeBetweenTelemetries}," +
                " strongly not enough telemetries (${describedSource.thresholdTelemetriesCount}/${describedSource.thresholdNumberOfTelemetries})" +
                " with confidence above threshold: ${describedSource.source.detectionSettings.intruderDetectionThreshold}",
            describedSource.source
        )
    }

    private fun eventSentForActivityRightAtThreshold(): Named<IntruderDetectionReportingSource> {
        val describedSource = getDescribedSource { thresholdTelemetriesCount -> thresholdTelemetriesCount }
        return named(
            "Event sent," +
                " time frame: ${describedSource.analysedTimeFrame}" +
                " time between telemetries: ${describedSource.timeBetweenTelemetries}," +
                " exactly enough telemetries (${describedSource.thresholdTelemetriesCount}/${describedSource.thresholdNumberOfTelemetries})" +
                " with confidence above threshold: ${describedSource.source.detectionSettings.intruderDetectionThreshold}",
            describedSource.source
        )
    }

    private fun eventSentForActivitySlightlyAboveThreshold(): Named<IntruderDetectionReportingSource> {
        val describedSource = getDescribedSource { thresholdTelemetriesCount -> thresholdTelemetriesCount + 1 }
        return named(
            "Event not sent," +
                " time frame: ${describedSource.analysedTimeFrame}" +
                " time between telemetries: ${describedSource.timeBetweenTelemetries}," +
                " just enough telemetries (${describedSource.thresholdTelemetriesCount}/${describedSource.thresholdNumberOfTelemetries})" +
                " with confidence above threshold: ${describedSource.source.detectionSettings.intruderDetectionThreshold}",
            describedSource.source
        )
    }

    private fun eventSentForActivityStronglyAboveThreshold(): Named<IntruderDetectionReportingSource> {
        val describedSource = getDescribedSource { thresholdTelemetriesCount ->
            (thresholdTelemetriesCount * 1.5).toInt()
        }
        return named(
            "Event not sent," +
                " time frame: ${describedSource.analysedTimeFrame}" +
                " time between telemetries: ${describedSource.timeBetweenTelemetries}," +
                " strongly enough telemetries (${describedSource.thresholdTelemetriesCount}/${describedSource.thresholdNumberOfTelemetries})" +
                " with confidence above threshold: ${describedSource.source.detectionSettings.intruderDetectionThreshold}",
            describedSource.source
        )
    }

    private inline fun getDescribedSource(telemetriesWithDetectionMapping: (thresholdTelemetriesCount: Int) -> Int): DescribedSource {
        val streamId = UUID.randomUUID().toString()
        val streamName = RandomStringUtils.randomAlphanumeric(10)
        val analysedTimeFrame = Random.nextInt(60..240).seconds
        val cumulativeEventOccurrenceTime = 0.45

        val analyticsEventingSettingsDTO = createSampleEventingSettingsDTO(
            reportingEnabled = true,
            analysedTimeFrameSeconds = analysedTimeFrame.inWholeSeconds.toInt(),
            cumulativeEventOccurrenceTime = BigDecimal.valueOf(cumulativeEventOccurrenceTime)
        )
        val intrusionThreshold = randomFloat(0.1f, 0.9f)
        val analyticsDetectionSettingsCache = IntruderDetectionSettingsCache(
            intruderDetectionThreshold = intrusionThreshold.toOutputBigDecimal()
        )
        val timeBetweenTelemetries = Random.nextDouble(0.5, 2.0).seconds
        val totalNumberOfTelemetries = (analysedTimeFrame / timeBetweenTelemetries).toInt()
        val thresholdTelemetriesCount =
            (analysedTimeFrame * cumulativeEventOccurrenceTime / timeBetweenTelemetries)
                .let { ceil(it).toInt() }
        val numberOfTelemetriesWithDetection =
            telemetriesWithDetectionMapping(thresholdTelemetriesCount).coerceAtMost(totalNumberOfTelemetries)
        val numberOfTelemetriesWithoutDetection = totalNumberOfTelemetries - numberOfTelemetriesWithDetection

        val telemetriesWithDetection = createIntruderDetectionTelemetries(
            streamId = streamId,
            numberOfTelemetries = numberOfTelemetriesWithDetection,
            confidenceFunction = { randomFloat(intrusionThreshold + 0.1f, 1f) },
            timeDeltaBetweenTelemetries = timeBetweenTelemetries
        )
        val telemetriesWithoutDetection = createIntruderDetectionTelemetries(
            streamId = streamId,
            numberOfTelemetries = numberOfTelemetriesWithoutDetection,
            confidenceFunction = { randomFloat(0.0f, intrusionThreshold - 0.1f) },
            initialTimestamp = telemetriesWithDetection.last().timestamp + timeBetweenTelemetries,
            timeDeltaBetweenTelemetries = timeBetweenTelemetries
        )

        val telemetryEntities = (telemetriesWithDetection + telemetriesWithoutDetection).map { it.toEntity() }
        val expectedSentEvent = (numberOfTelemetriesWithDetection >= thresholdTelemetriesCount).then {
            IntruderDetectionReportingEventData(
                streamId = streamId,
                analysedTimeFrameStart = telemetryEntities.first().timestamp,
                analysedTimeFrameEnd = telemetryEntities.last().timestamp,
                cumulatedTimeEventOccurrence = numberOfTelemetriesWithDetection * timeBetweenTelemetries,
                currentIntrusionThreshold = intrusionThreshold.toOutputBigDecimal(),
                analysisIntervalSeconds = analyticsEventingSettingsDTO.reportingSettings.analysisIntervalSeconds,
                streamName = streamName
            )
        }
        val source = IntruderDetectionReportingSource(
            streamId = streamId,
            streamName = streamName,
            eventingSettings = analyticsEventingSettingsDTO,
            detectionSettings = analyticsDetectionSettingsCache,
            telemetryEntities = telemetryEntities,
            expectedSentEvent = expectedSentEvent
        )
        return DescribedSource(
            source = source,
            analysedTimeFrame = analysedTimeFrame,
            timeBetweenTelemetries = timeBetweenTelemetries,
            thresholdNumberOfTelemetries = thresholdTelemetriesCount,
            thresholdTelemetriesCount = numberOfTelemetriesWithDetection
        )
    }

    private data class DescribedSource(
        val source: IntruderDetectionReportingSource,
        val analysedTimeFrame: Duration,
        val timeBetweenTelemetries: Duration,
        val thresholdTelemetriesCount: Int,
        val thresholdNumberOfTelemetries: Int
    )

    data class IntruderDetectionReportingSource(
        val streamId: String,
        val streamName: String,
        val eventingSettings: AnalyticsEventingSettingsDTO,
        val detectionSettings: IntruderDetectionSettingsCache,
        val telemetryEntities: List<Telemetry>,
        val expectedSentEvent: IntruderDetectionReportingEventData?
    )
}
