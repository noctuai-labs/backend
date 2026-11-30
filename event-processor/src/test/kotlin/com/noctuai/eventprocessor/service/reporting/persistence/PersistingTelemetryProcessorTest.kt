package com.noctuai.eventprocessor.service.reporting.persistence

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.dto.telemetry.mapper.toTelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.toVpaTelemetryDTO
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toEnumSet
import com.noctuai.eventprocessor.collection.createRandomTelemetry
import com.noctuai.eventprocessor.collection.getStreamIdAndVpaStreamIdMockingCache
import com.noctuai.eventprocessor.service.PersistingTelemetryProcessor
import com.noctuai.eventprocessor.service.TelemetryService
import com.noctuai.persistence.model.analytics.Telemetry
import com.noctuai.persistence.repository.TelemetryRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.time.times

private val SAVE_INTERVAL = 600.milliseconds
private val ALLOWED_INTERVAL_MARGIN = 200.milliseconds

class PersistingTelemetryProcessorTest {
    private val telemetryRepository = mockk<TelemetryRepository>()
    private val availableAnalyticsService = mockk<AvailableAnalyticsService>()
    private val streamVpaIdCache = mockk<StreamVpaIdCache>()
    private fun getTestedProcessor() = PersistingTelemetryProcessor(
        telemetryRepository = telemetryRepository,
        reportEventModeConfig = mockk {
            every { persistence.batchSaveIntervalMillis } returns SAVE_INTERVAL.inWholeMilliseconds
        }
    )

    private fun getTelemetryService() = TelemetryService(
        telemetryProcessors = listOf(getTestedProcessor()),
        telemetryDispatcher = Dispatchers.Default,
        availableAnalyticsService = availableAnalyticsService,
        streamVpaIdCache = streamVpaIdCache
    )

    @Test
    fun `should persist all processed telemetries in batches using configured batch save interval`() {
        runBlocking {
            // Given
            val vpaStreamIdToStreamIdMap = List(10) {
                getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache)
            }.associate { it.second to it.first }
            vpaStreamIdToStreamIdMap.forEach {
                every {
                    availableAnalyticsService.getActiveAnalyticsForStream(it.value)
                } returns AnalyticsType.entries.toEnumSet()
            }
            val totalTelemetriesSendingTime = 5.seconds
            val delayBetweenTelemetriesForSingleStream = 20.milliseconds
            val telemetriesPerStream =
                (totalTelemetriesSendingTime / delayBetweenTelemetriesForSingleStream).roundToInt()
            val initialTimestamp = OffsetDateTime.now()
            val saveInvocations = mutableListOf<TelemetrySaveAllInvocation>()
            recordSaveAllInvocationsSimulatingProcessing(saveInvocations)

            val vpaTelemetryBatches = List(telemetriesPerStream) { telemetryNumber ->
                vpaStreamIdToStreamIdMap.map { (vpaStreamId, streamId) ->
                    createRandomTelemetry(
                        streamId = streamId,
                        timestamp = initialTimestamp + (telemetryNumber * delayBetweenTelemetriesForSingleStream),
                        includePPE = true
                    ).toVpaTelemetryDTO(vpaStreamId)
                }
            }

            // When
            val telemetryService = getTelemetryService()
            processTelemetriesInBatchesWithDelays(
                telemetryBatches = vpaTelemetryBatches,
                delayBetweenTelemetriesForSingleStream = delayBetweenTelemetriesForSingleStream,
                telemetryService = telemetryService
            )
            delay(SAVE_INTERVAL)

            val durationsBetweenCalls = saveInvocations.getDurationsBetweenCalls()
            val allSavedTelemetriesData =
                saveInvocations.flatMap { invocation -> invocation.telemetries.map { it.telemetryData } }

            // Then
            assertThat(durationsBetweenCalls).allMatch { (it - SAVE_INTERVAL).absoluteValue < ALLOWED_INTERVAL_MARGIN }
            val allTelemetriesPassedForProcessing =
                vpaTelemetryBatches.flatten().map { it.toTelemetryDTO(vpaStreamIdToStreamIdMap[it.vpaStreamId]!!) }
            assertThat(allSavedTelemetriesData).containsExactlyInAnyOrderElementsOf(allTelemetriesPassedForProcessing)
        }
    }

    private suspend fun processTelemetriesInBatchesWithDelays(
        telemetryBatches: List<List<VPATelemetryDTO>>,
        delayBetweenTelemetriesForSingleStream: Duration,
        telemetryService: TelemetryService
    ) {
        val timeMarkBeforeProcessing = TimeSource.Monotonic.markNow()
        telemetryBatches.forEachIndexed { index, batch ->
            val expectedDelayAfterProcessing = (index + 1) * delayBetweenTelemetriesForSingleStream
            batch.forEach { telemetryService.processTelemetry(it) }
            delay(expectedDelayAfterProcessing - timeMarkBeforeProcessing.elapsedNow())
        }
    }

    private fun recordSaveAllInvocationsSimulatingProcessing(saveInvocations: MutableList<TelemetrySaveAllInvocation>) {
        every {
            telemetryRepository.saveAll<Telemetry>(any())
        } answers {
            firstArg<List<Telemetry>>().also {
                saveInvocations += TelemetrySaveAllInvocation(timestampNanos = invocation.timestamp, telemetries = it)
            }
        }
    }

    private fun List<TelemetrySaveAllInvocation>.getDurationsBetweenCalls() =
        sortedBy { it.timestampNanos }
            .zipWithNext { first, second -> (second.timestampNanos - first.timestampNanos).nanoseconds }

    private data class TelemetrySaveAllInvocation(val timestampNanos: Long, val telemetries: List<Telemetry>)
}
