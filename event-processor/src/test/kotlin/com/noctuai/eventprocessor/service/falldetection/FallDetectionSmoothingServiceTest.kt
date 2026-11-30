package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.eventprocessor.model.FallDetectionAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.falldetection.FallDetectionItem
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

private const val EXPONENTIAL_SMOOTHING_RATE = 0.85f

@TestInstance(Lifecycle.PER_CLASS)
class FallDetectionSmoothingServiceTest {
    private val fallDetectionThresholdsCache = mockk<AnalyticsDetectionSettingsCacheService>()
    private val tested = FallDetectionSmoothingService(
        analyticsDetectionSettingsCacheService = fallDetectionThresholdsCache,
        exponentialSmoothingRate = EXPONENTIAL_SMOOTHING_RATE
    )

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("singleTelemetrySource")
    fun `should return proper global smoothing result of single telemetry processing`(
        telemetry: FallDetectionTelemetry,
        mockedThreshold: Float
    ) {
        // Given
        every {
            fallDetectionThresholdsCache.getAnalyticsDetectionSettings(telemetry.streamId, AnalyticsType.FallDetection)
        } returns FallDetectionAnalyticsDetectionSettingsCache(mockedThreshold.toBigDecimal())

        val expectedFallConfidence = telemetry.detectedPeople.maxOf { it.fallConfidence }
        val expectedSmoothingResult = FallDetectionSmoothingResult(
            currentFallConfidence = expectedFallConfidence,
            telemetryTimestamp = telemetry.timestamp,
            detectionThreshold = mockedThreshold
        )

        // When
        val result = tested.processTelemetry(telemetry)

        // Then
        assertThat(result).isEqualTo(expectedSmoothingResult)
    }

    @RepeatedTest(10)
    fun `should return proper calculated smoothing result of multiple consecutive telemetries`() {
        // Given
        val mockedThreshold = randomFloat(0.75f, 1.0f)
        val initialTimestamp = OffsetDateTime.now()
        val streamId = UUID.randomUUID().toString()
        val telemetries = List(50) { n ->
            createRandomFallDetectionTelemetry(
                timestamp = initialTimestamp.plusSeconds(n.toLong()),
                streamId = streamId
            )
        }
        every {
            fallDetectionThresholdsCache.getAnalyticsDetectionSettings(streamId, AnalyticsType.FallDetection)
        } returns FallDetectionAnalyticsDetectionSettingsCache(mockedThreshold.toBigDecimal())
        val expectedFallConfidences = telemetries
            .map { telemetry -> telemetry.detectedPeople.maxOf { it.fallConfidence } }
            .runningReduce { resultConfidence, newConfidence ->
                resultConfidence * EXPONENTIAL_SMOOTHING_RATE + newConfidence * (1 - EXPONENTIAL_SMOOTHING_RATE)
            }

        val expectedSmoothingResults = telemetries.zip(expectedFallConfidences)
            .map { (telemetry, expectedFallConfidence) ->
                FallDetectionSmoothingResult(
                    currentFallConfidence = expectedFallConfidence,
                    telemetryTimestamp = telemetry.timestamp,
                    detectionThreshold = mockedThreshold
                )
            }

        // When
        val telemetrySmoothingResults = telemetries.map { tested.processTelemetry(it) }

        // Then
        assertThat(telemetrySmoothingResults).isEqualTo(expectedSmoothingResults)
    }

    @Test
    fun `should calculate smoothing results for different streams independently`() {
        // Given
        val telemetryDatas = List(10) {
            val streamId = UUID.randomUUID().toString()
            SingleTelemetryStreamData(
                streamId = streamId,
                mockedThreshold = randomFloat(0.5f, 1f),
                telemetry = createRandomFallDetectionTelemetry(streamId = streamId)
            )
        }
        telemetryDatas.forEach {
            every {
                fallDetectionThresholdsCache.getAnalyticsDetectionSettings(it.streamId, AnalyticsType.FallDetection)
            } returns FallDetectionAnalyticsDetectionSettingsCache(it.mockedThreshold.toBigDecimal())
        }
        val expectedSmoothingResultsPerData = telemetryDatas.associateWith { telemetryData ->
            val expectedFallConfidence = telemetryData.telemetry.detectedPeople.maxOf { it.fallConfidence }
            FallDetectionSmoothingResult(
                currentFallConfidence = expectedFallConfidence,
                telemetryTimestamp = telemetryData.telemetry.timestamp,
                detectionThreshold = telemetryData.mockedThreshold
            )
        }

        // When
        val actualSmoothingResultsPerData = telemetryDatas.associateWith { tested.processTelemetry(it.telemetry) }

        // Then
        assertThat(actualSmoothingResultsPerData).isEqualTo(expectedSmoothingResultsPerData)
    }

    private fun singleTelemetrySource() = List(10) {
        Arguments.of(
            createRandomFallDetectionTelemetry(
                timestamp = OffsetDateTime.now().minusSeconds(Random.nextLong(100, 100_000))
            ),
            randomFloat(0.75f, 1.0f)
        )
    }

    private fun createRandomFallDetectionTelemetry(
        timestamp: OffsetDateTime = OffsetDateTime.now(),
        streamId: String = UUID.randomUUID().toString()
    ) = FallDetectionTelemetry(
        streamId = streamId,
        detectedPeople = List(Random.nextInt(1, 10)) {
            FallDetectionItem(
                fallConfidence = Random.nextFloat(),
                bbox = createRandomBoundingBox()
            )
        },
        timestamp = timestamp
    )

    private data class SingleTelemetryStreamData(
        val streamId: String,
        val mockedThreshold: Float,
        val telemetry: FallDetectionTelemetry
    )
}
