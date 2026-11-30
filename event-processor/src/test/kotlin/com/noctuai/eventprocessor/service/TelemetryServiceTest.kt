package com.noctuai.eventprocessor.service

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.atLeast
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.toVpaTelemetryDTO
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.pollDelay
import com.noctuai.commons.utils.pollInterval
import com.noctuai.eventprocessor.collection.createRandomTelemetry
import com.noctuai.eventprocessor.collection.getStreamIdAndVpaStreamIdMockingCache
import com.noctuai.eventprocessor.service.bedexit.BedExitTelemetryProcessor
import com.noctuai.eventprocessor.service.falldetection.FallDetectionTelemetryProcessor
import com.noctuai.eventprocessor.service.firesmoke.FireSmokeTelemetryProcessor
import com.noctuai.eventprocessor.utils.processorMockK
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import org.awaitility.kotlin.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.time.OffsetDateTime
import java.util.concurrent.Executors
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val MAX_PARALLEL_TASKS = 16

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
internal class TelemetryServiceTest {
    private val mockedProcessors = listOf(
        processorMockK<BedExitTelemetryProcessor>(AnalyticsType.BedExit),
        processorMockK<FallDetectionTelemetryProcessor>(AnalyticsType.FallDetection),
        processorMockK<FireSmokeTelemetryProcessor>(AnalyticsType.FireSmoke)
    )
    private val supportedAnalytics = mockedProcessors.flatMap { it.supportedAnalytics }.toSet()
    private val availableAnalyticsService = mockk<AvailableAnalyticsService>()
    private val streamVpaIdCache = mockk<StreamVpaIdCache>()

    private lateinit var dispatcher: CoroutineDispatcher
    private lateinit var tested: TelemetryService

    @BeforeEach
    fun setUp() {
        mockedProcessors.forEach { coJustRun { it.processTelemetry(any()) } }
        dispatcher = Executors.newFixedThreadPool(MAX_PARALLEL_TASKS).asCoroutineDispatcher()
        tested = TelemetryService(
            telemetryProcessors = mockedProcessors,
            telemetryDispatcher = dispatcher,
            availableAnalyticsService = availableAnalyticsService,
            streamVpaIdCache = streamVpaIdCache
        )
    }

    @AfterEach
    fun cleanUp() {
        dispatcher.cancelChildren()
        clearAllMocks()
    }

    @Test
    fun `should correctly delegate processing of TelemetryDTO`() {
        // Given
        val (streamId, vpaStreamId) = getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache)
        every { availableAnalyticsService.getActiveAnalyticsForStream(streamId) } returns supportedAnalytics
        val telemetryDTO = createRandomTelemetryWithSupportedAnalytics(streamId)
        val vpaTelemetryDTO = telemetryDTO.toVpaTelemetryDTO(vpaStreamId)
        mockedProcessors.forEach { coJustRun { it.processTelemetry(telemetryDTO) } }

        // When
        tested.processTelemetry(vpaTelemetryDTO)

        // Then
        await.atMost(2.seconds).untilAsserted {
            mockedProcessors.forEach {
                coVerify(exactly = 1) { it.processTelemetry(telemetryDTO) }
            }
        }
    }

    @Test
    fun `should process telemetries for different streams independently in parallel`() {
        // Given
        val maxParallelStreamIdsCount = MAX_PARALLEL_TASKS / mockedProcessors.size
        val streamIdsToVpaStreamIds =
            List(maxParallelStreamIdsCount) { getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache) }.toMap()
        streamIdsToVpaStreamIds.forEach { mockActiveAnalyticsForStream(it.key) }
        val telemetries = streamIdsToVpaStreamIds.map { createRandomTelemetryWithSupportedAnalytics(it.key) }
        val mockedProcessingTime = 10.seconds

        mockProcessingTimeForEachProcessor(mockedProcessingTime)

        // When
        telemetries.forEach {
            tested.processTelemetry(payload = it.toVpaTelemetryDTO(streamIdsToVpaStreamIds[it.streamId]!!))
        }

        // Then
        await.pollDelay(2.seconds).untilAsserted {
            telemetries.forEach { telemetry ->
                mockedProcessors.forEach {
                    coVerify { it.processTelemetry(telemetry) }
                }
            }
        }
    }

    @Test
    fun `should process telemetries for same stream sequentially in correct order`() {
        // Given
        val (streamId, vpaStreamId) = getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache)
        mockActiveAnalyticsForStream(streamId)
        val maxTelemetries = MAX_PARALLEL_TASKS / mockedProcessors.size
        val telemetries = List(maxTelemetries) { createRandomTelemetryWithSupportedAnalytics(streamId) }
        val mockedProcessingTime = 1.seconds
        mockProcessingTimeForEachProcessor(mockedProcessingTime)

        val minTimeBeforeLastBatchInvocation = mockedProcessingTime * (telemetries.size - 1)
        val minTimeBeforeLastBatchInvocationWithProcessingMargin = minTimeBeforeLastBatchInvocation * 0.9
        val maxTimeBeforeLastBatchInvocation = mockedProcessingTime * telemetries.size

        // When
        telemetries.forEach { tested.processTelemetry(payload = it.toVpaTelemetryDTO(vpaStreamId)) }

        // Then
        await
            .atLeast(minTimeBeforeLastBatchInvocationWithProcessingMargin)
            .atMost(maxTimeBeforeLastBatchInvocation)
            .untilAsserted {
                mockedProcessors.forEach { processor ->
                    coVerifyOrder {
                        telemetries.forEach {
                            processor.processTelemetry(it)
                        }
                    }
                }
            }
    }

    @Test
    fun `should process telemetries for same stream sequentially in correct order while maintaining parallel processing per stream`() {
        // Given
        val maxParallelStreamIds = MAX_PARALLEL_TASKS / mockedProcessors.size
        val streamIdToVpaStreamIdMap = List(maxParallelStreamIds) {
            getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache)
        }.toMap()
        streamIdToVpaStreamIdMap.forEach { mockActiveAnalyticsForStream(it.key) }
        val telemetriesPerStream = 3
        val shuffledTelemetries = streamIdToVpaStreamIdMap.flatMap { (streamId, _) ->
            List(telemetriesPerStream) { createRandomTelemetryWithSupportedAnalytics(streamId) }
        }.shuffled()
        val mockedProcessingTime = 2.seconds
        mockProcessingTimeForEachProcessor(mockedProcessingTime)

        val minTimeBeforeLastBatchInvocation = (mockedProcessingTime * (telemetriesPerStream - 1))
        val minTimeBeforeLastBatchInvocationWithProcessingMargin = minTimeBeforeLastBatchInvocation * 0.9
        val maxTimeBeforeLastBatchInvocation = mockedProcessingTime * telemetriesPerStream

        // When
        shuffledTelemetries.forEach {
            val vpaStreamId = streamIdToVpaStreamIdMap[it.streamId]!!
            tested.processTelemetry(payload = it.toVpaTelemetryDTO(vpaStreamId))
        }

        // Then
        await
            .atLeast(minTimeBeforeLastBatchInvocationWithProcessingMargin)
            .atMost(maxTimeBeforeLastBatchInvocation)
            .untilAsserted {
                val groupedTelemetries = shuffledTelemetries.groupBy { it.streamId }
                groupedTelemetries.values.forEach { telemetries ->
                    mockedProcessors.forEach { processor ->
                        coVerifyOrder {
                            telemetries.forEach {
                                processor.processTelemetry(it)
                            }
                        }
                    }
                }
            }
    }

    @Test
    fun `should omit processors whose supported analytics do not intersect with active analytics for stream`() {
        // Given
        val (streamId, vpaStreamId) = getStreamIdAndVpaStreamIdMockingCache(streamVpaIdCache)
        val telemetryDTO = createRandomTelemetryWithSupportedAnalytics(streamId)
        val vpaTelemetryDTO = telemetryDTO.toVpaTelemetryDTO(vpaStreamId)
        val mockedSupportedAnalytics = enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.BedExit)
        every {
            availableAnalyticsService.getActiveAnalyticsForStream(telemetryDTO.streamId)
        } returns mockedSupportedAnalytics

        val processorsExpectedToBeCalled = mockedProcessors.filter {
            (it.supportedAnalytics intersect mockedSupportedAnalytics).isNotEmpty()
        }.toSet()
        val processorsNotExpectedToBeCalled = mockedProcessors - processorsExpectedToBeCalled

        // When
        tested.processTelemetry(vpaTelemetryDTO)

        // Then
        await.atMost(200.milliseconds).pollInterval(10.milliseconds).untilAsserted {
            processorsExpectedToBeCalled.forEach { processor ->
                coVerify(exactly = 1) { processor.processTelemetry(telemetryDTO) }
            }
            processorsNotExpectedToBeCalled.forEach { processor ->
                coVerify(exactly = 0) { processor.processTelemetry(any()) }
            }
        }
    }

    private fun mockProcessingTimeForEachProcessor(mockedProcessingTime: Duration) {
        mockedProcessors.forEach { processor ->
            coEvery {
                processor.processTelemetry(any())
            } coAnswers {
                delay(mockedProcessingTime)
            }
        }
    }

    private fun createRandomTelemetryWithSupportedAnalytics(streamId: String) = createRandomTelemetry(
        streamId = streamId,
        timestamp = OffsetDateTime.now(),
        includePPE = true,
        includeFallDetection = true,
        includeFireSmoke = true
    )

    private fun mockActiveAnalyticsForStream(streamId: String) {
        every { availableAnalyticsService.getActiveAnalyticsForStream(streamId) } returns supportedAnalytics
    }
}
