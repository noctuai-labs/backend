package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.sources.FallDetectionMetadataServiceTestSources
import com.noctuai.eventprocessor.sources.FallDetectionMetadataSource
import io.mockk.clearAllMocks
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

@TestInstance(Lifecycle.PER_CLASS)
class FallDetectionMetadataServiceTest {
    private fun getTestedService() = FallDetectionMetadataService()

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("fallDetectionUpdateSource")
    fun `should update and return proper metadata for FallDetection and after processing multiple telemetries`(
        fallDetectionMetadataSource: FallDetectionMetadataSource
    ) {
        // Given
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = fallDetectionMetadataSource.minEventSeconds,
            nextEventCooldownSeconds = 99
        )
        val tested = getTestedService()

        // When
        fallDetectionMetadataSource.telemetryDatas.forEach {
            tested.notifyAboutTelemetryUpdate(
                streamId = fallDetectionMetadataSource.streamId,
                fallDetectionSmoothingResult = it.smoothingResult,
                numberOfPeopleOnFrame = it.numberOfPeopleOnFrame,
                eventingSettings = eventingSettings
            )
        }
        val result = tested.getAnalyticsMetadata(fallDetectionMetadataSource.streamId, AnalyticsType.FallDetection)

        // Then
        assertThat(result).isEqualTo(fallDetectionMetadataSource.expectedMetadataAfterProcessing)
    }

    @Test
    fun `should throw MetadataNotFoundException when querying for non-existing metadata`() {
        // Given
        val tested = getTestedService()

        // Expect
        assertThrows<MetadataNotFoundException> {
            tested.getAnalyticsMetadata(
                streamId = UUID.randomUUID().toString(),
                analyticsType = AnalyticsType.FallDetection
            )
        }
    }

    @Test
    fun `should remove FallDetection stream metadata successfully`() {
        // Given
        val tested = getTestedService()
        val streamId = UUID.randomUUID().toString()
        val eventingSettings = createSampleEventingSettingsDTO()

        tested.notifyAboutTelemetryUpdate(
            streamId = streamId,
            fallDetectionSmoothingResult = createRandomSmoothingResult(),
            numberOfPeopleOnFrame = Random.nextInt(10),
            eventingSettings = eventingSettings
        )

        // When
        tested.removeStreamAnalyticsMetadata(streamId)

        // Then
        assertThrows<MetadataNotFoundException> { tested.getAnalyticsMetadata(streamId, AnalyticsType.FallDetection) }
    }

    private fun fallDetectionUpdateSource() = FallDetectionMetadataServiceTestSources.fallDetectionUpdateSource()

    private fun createRandomSmoothingResult() = FallDetectionSmoothingResult(
        currentFallConfidence = Random.nextFloat(),
        detectionThreshold = Random.nextFloat(),
        telemetryTimestamp = OffsetDateTime.now()
    )
}
