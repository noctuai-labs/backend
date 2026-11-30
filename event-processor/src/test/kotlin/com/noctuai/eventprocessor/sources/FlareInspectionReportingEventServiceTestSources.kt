package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.utils.minus
import com.noctuai.eventprocessor.collection.FlareInspectionFireSmokeValue
import com.noctuai.eventprocessor.collection.FlareInspectionSimpleZone
import com.noctuai.eventprocessor.collection.createFlareInspectionTelemetryDTO
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionReportingEventData
import com.noctuai.persistence.model.analytics.Telemetry
import org.junit.jupiter.api.Named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

object FlareInspectionReportingEventServiceTestSources {

    fun reportingSource() = listOf(
        eventsSentAfter60secondsZonesNotChanging(),
        eventsSentAfter60secondsZonesChangingBetweenTelemetries()
    )

    private fun eventsSentAfter60secondsZonesNotChanging(): Named<FlareInspectionReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analysedTimeFrameSeconds = 60
        val cumulativeEventOccurrenceTimeFraction = 0.45
        val reportingSettings = ReportingAnalyticsSettingsDTO(
            isEnabled = true,
            analysedTimeFrameSeconds = analysedTimeFrameSeconds,
            analysisIntervalSeconds = 4,
            cumulativeEventOccurrenceTime = cumulativeEventOccurrenceTimeFraction.toBigDecimal()
        )
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = 0.5.toBigDecimal(),
            smokeThreshold = 0.5.toBigDecimal()
        )

        val zoneIds = List(30) { UUID.randomUUID().toString() }

        val initialTimestamp = OffsetDateTime.now()
        val timeBetweenTelemetriesSeconds = 5
        val telemetriesTimestamps = (analysedTimeFrameSeconds downTo 0 step timeBetweenTelemetriesSeconds)
            .map { initialTimestamp - it.seconds }

        val zoneStatesPerTimestamp = telemetriesTimestamps.associateWith {
            zoneIds.map { randomSimpleZone(it) }
        }

        val telemetries = zoneStatesPerTimestamp.map { (timestamp, zones) ->
            Telemetry(
                streamId = streamId,
                timestamp = timestamp,
                telemetryData = createFlareInspectionTelemetryDTO(
                    streamId = streamId,
                    timestamp = timestamp,
                    zones = zones
                )
            )
        }

        val analysedFrameStart = telemetriesTimestamps.min()
        val analysedFrameEnd = telemetriesTimestamps.max()

        val simpleZonesPerId = zoneIds.associateWith { zoneId ->
            zoneStatesPerTimestamp.values.map { it.single { zone -> zone.zoneId == zoneId } }
        }

        val expectedSmokeDetectedSecondsPerZone = simpleZonesPerId
            .mapValues { (_, zoneValues) ->
                zoneValues.zipWithNext()
                    .count { it.first.smoke.confidence >= analyticsDetectionSettingsCache.smokeThreshold.toFloat() }
                    .let { it * timeBetweenTelemetriesSeconds }
            }

        val expectedFireNotDetectedSecondsPerZone = simpleZonesPerId
            .mapValues { (_, zoneValues) ->
                zoneValues.zipWithNext()
                    .count { it.first.fire.confidence < analyticsDetectionSettingsCache.fireThreshold.toFloat() }
                    .let { it * timeBetweenTelemetriesSeconds }
            }

        val expectedSmokeDetectedEvents = expectedSmokeDetectedSecondsPerZone
            .filterValues { (it.toDouble() / analysedTimeFrameSeconds) >= cumulativeEventOccurrenceTimeFraction }
            .map { (zoneId, totalTimeSeconds) ->
                FlareInspectionReportingEventData(
                    id = UUID.randomUUID(),
                    streamId = streamId,
                    zoneId = zoneId,
                    eventType = FlareInspectionEventType.SMOKE_DETECTED,
                    cumulatedTimeEventOccurrence = totalTimeSeconds.seconds,
                    currentFireThreshold = analyticsDetectionSettingsCache.fireThreshold,
                    currentSmokeThreshold = analyticsDetectionSettingsCache.smokeThreshold,
                    analysisIntervalSeconds = reportingSettings.analysisIntervalSeconds,
                    analysedTimeFrameStart = analysedFrameStart,
                    analysedTimeFrameEnd = analysedFrameEnd
                )
            }

        val expectedFireNotDetectedEvents = expectedFireNotDetectedSecondsPerZone
            .filterValues { (it.toDouble() / analysedTimeFrameSeconds) >= cumulativeEventOccurrenceTimeFraction }
            .map { (zoneId, totalTimeSeconds) ->
                FlareInspectionReportingEventData(
                    id = UUID.randomUUID(),
                    streamId = streamId,
                    zoneId = zoneId,
                    eventType = FlareInspectionEventType.FIRE_NOT_DETECTED,
                    cumulatedTimeEventOccurrence = totalTimeSeconds.seconds,
                    currentFireThreshold = analyticsDetectionSettingsCache.fireThreshold,
                    currentSmokeThreshold = analyticsDetectionSettingsCache.smokeThreshold,
                    analysisIntervalSeconds = reportingSettings.analysisIntervalSeconds,
                    analysedTimeFrameStart = analysedFrameStart,
                    analysedTimeFrameEnd = analysedFrameEnd
                )
            }

        val source = FlareInspectionReportingEventTestSource(
            streamId = streamId,
            reportingAnalyticsSettingsDTO = reportingSettings,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetries,
            expectedEventsToSend = expectedSmokeDetectedEvents + expectedFireNotDetectedEvents
        )
        return Named.named(
            "For time frame of ${reportingSettings.analysedTimeFrameSeconds} seconds" +
                " ${expectedSmokeDetectedEvents.size} smoke and $expectedFireNotDetectedEvents fire events were sent",
            source
        )
    }

    private fun eventsSentAfter60secondsZonesChangingBetweenTelemetries(): Named<FlareInspectionReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analysedTimeFrameSeconds = 60
        val cumulativeEventOccurrenceTimeFraction = 0.45
        val reportingSettings = ReportingAnalyticsSettingsDTO(
            isEnabled = true,
            analysedTimeFrameSeconds = analysedTimeFrameSeconds,
            analysisIntervalSeconds = 4,
            cumulativeEventOccurrenceTime = cumulativeEventOccurrenceTimeFraction.toBigDecimal()
        )
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = 0.5.toBigDecimal(),
            smokeThreshold = 0.5.toBigDecimal()
        )

        val allZoneIds = List(30) { UUID.randomUUID().toString() }

        val initialTimestamp = OffsetDateTime.now()
        val timeBetweenTelemetriesSeconds = 5
        val telemetriesTimestamps = (analysedTimeFrameSeconds downTo 0 step timeBetweenTelemetriesSeconds)
            .map { initialTimestamp - it.seconds }
        val analysedFrameStart = telemetriesTimestamps.min()
        val analysedFrameEnd = telemetriesTimestamps.max()

        val zoneStatesPerTimestamp = telemetriesTimestamps.associateWith {
            allZoneIds.map { randomSimpleZone(it) }
        }

        val telemetries = zoneStatesPerTimestamp.map { (timestamp, zones) ->
            Telemetry(
                streamId = streamId,
                timestamp = timestamp,
                telemetryData = createFlareInspectionTelemetryDTO(
                    streamId = streamId,
                    timestamp = timestamp,
                    zones = zones.shuffled().drop(Random.nextInt(zones.size / 3))
                )
            )
        }

        val simpleZonesPerIdIncludingEmpties = allZoneIds.associateWith { zoneId ->
            zoneStatesPerTimestamp.values.zip(telemetries)
                .map { (zoneStates, telemetry) ->
                    zoneStates
                        .single { zone -> zone.zoneId == zoneId }
                        .takeIf { it.zoneId in telemetry.telemetryData.analytics.flareInspection!!.value.monitoringZones }
                }
        }

        val expectedSmokeDetectedSecondsPerZone = simpleZonesPerIdIncludingEmpties
            .mapValues { (_, zoneValues) ->
                zoneValues.zipWithNext()
                    .mapNotNullPairValues()
                    .count {
                        it.first.smoke.confidence >= analyticsDetectionSettingsCache.smokeThreshold.toFloat()
                    }.let { it * timeBetweenTelemetriesSeconds }
            }

        val expectedFireNotDetectedSecondsPerZone = simpleZonesPerIdIncludingEmpties
            .mapValues { (_, zoneValues) ->
                zoneValues.zipWithNext()
                    .mapNotNullPairValues()
                    .count {
                        it.first.fire.confidence < analyticsDetectionSettingsCache.fireThreshold.toFloat()
                    }.let { it * timeBetweenTelemetriesSeconds }
            }

        val expectedSmokeDetectedEvents = expectedSmokeDetectedSecondsPerZone
            .filterValues { (it.toDouble() / analysedTimeFrameSeconds) >= cumulativeEventOccurrenceTimeFraction }
            .map { (zoneId, totalTimeSeconds) ->
                FlareInspectionReportingEventData(
                    id = UUID.randomUUID(),
                    streamId = streamId,
                    zoneId = zoneId,
                    eventType = FlareInspectionEventType.SMOKE_DETECTED,
                    cumulatedTimeEventOccurrence = totalTimeSeconds.seconds,
                    currentFireThreshold = analyticsDetectionSettingsCache.fireThreshold,
                    currentSmokeThreshold = analyticsDetectionSettingsCache.smokeThreshold,
                    analysisIntervalSeconds = reportingSettings.analysisIntervalSeconds,
                    analysedTimeFrameStart = analysedFrameStart,
                    analysedTimeFrameEnd = analysedFrameEnd
                )
            }

        val expectedFireNotDetectedEvents = expectedFireNotDetectedSecondsPerZone
            .filterValues { (it.toDouble() / analysedTimeFrameSeconds) >= cumulativeEventOccurrenceTimeFraction }
            .map { (zoneId, totalTimeSeconds) ->
                FlareInspectionReportingEventData(
                    id = UUID.randomUUID(),
                    streamId = streamId,
                    zoneId = zoneId,
                    eventType = FlareInspectionEventType.FIRE_NOT_DETECTED,
                    cumulatedTimeEventOccurrence = totalTimeSeconds.seconds,
                    currentFireThreshold = analyticsDetectionSettingsCache.fireThreshold,
                    currentSmokeThreshold = analyticsDetectionSettingsCache.smokeThreshold,
                    analysisIntervalSeconds = reportingSettings.analysisIntervalSeconds,
                    analysedTimeFrameStart = analysedFrameStart,
                    analysedTimeFrameEnd = analysedFrameEnd
                )
            }

        val source = FlareInspectionReportingEventTestSource(
            streamId = streamId,
            reportingAnalyticsSettingsDTO = reportingSettings,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetries,
            expectedEventsToSend = expectedSmokeDetectedEvents + expectedFireNotDetectedEvents
        )
        return Named.named(
            "For time frame of ${reportingSettings.analysedTimeFrameSeconds} seconds" +
                " and zoneIds changing randomly between telemetries" +
                " ${expectedSmokeDetectedEvents.size} smoke and ${expectedFireNotDetectedEvents.size} fire events were sent",
            source
        )
    }

    private fun randomSimpleZone(zoneId: String) = FlareInspectionSimpleZone(
        zoneId = zoneId,
        fire = FlareInspectionFireSmokeValue(
            status = TelemetryFlareInspectionFireSmokeStatus.entries.random(),
            confidence = Random.nextFloat()
        ),
        smoke = FlareInspectionFireSmokeValue(
            status = TelemetryFlareInspectionFireSmokeStatus.entries.random(),
            confidence = Random.nextFloat()
        )
    )

    data class FlareInspectionReportingEventTestSource(
        val streamId: String,
        val reportingAnalyticsSettingsDTO: ReportingAnalyticsSettingsDTO,
        val analyticsDetectionSettingsCache: FireBasedAnalyticsDetectionSettingsCache,
        val telemetryEntities: List<Telemetry>,
        val expectedEventsToSend: List<FlareInspectionReportingEventData>
    )
}

@Suppress("UNCHECKED_CAST")
private fun <T> List<Pair<T?, T?>>.mapNotNullPairValues() =
    filter { it.first != null && it.second != null } as List<Pair<T, T>>
