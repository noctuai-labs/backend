package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.sources.IntruderDetectionMetadataServiceTestSources
import com.noctuai.eventprocessor.sources.IntruderDetectionMetadataSource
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
import kotlin.random.nextInt

@TestInstance(Lifecycle.PER_CLASS)
class IntruderDetectionMetadataServiceTest {
    private fun getTestedService() = IntruderDetectionMetadataService()

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("intruderDetectionUpdateSource")
    fun `should update and return proper metadata for Intruder Detection and after processing multiple telemetries`(
        source: IntruderDetectionMetadataSource
    ) {
        // Given
        val tested = getTestedService()

        // When
        source.incomingTelemetries.forEach {
            tested.updateAnalyticsMetadata(
                telemetry = it.telemetry,
                smoothingResult = it.smoothingResult,
                eventingSettings = source.eventingSettings
            )
        }
        val result = tested.getAnalyticsMetadata(source.streamId, AnalyticsType.IntruderDetection)

        // Then
        assertThat(result).isEqualTo(source.expectedMetadataAfterProcessing)
    }

    @Test
    fun `should throw MetadataNotFoundException when querying for non-existing metadata`() {
        // Given
        val tested = getTestedService()

        // Expect
        assertThrows<MetadataNotFoundException> {
            tested.getAnalyticsMetadata(
                streamId = UUID.randomUUID().toString(),
                analyticsType = AnalyticsType.IntruderDetection
            )
        }
    }

    @Test
    fun `should remove Intruder Detection stream metadata successfully`() {
        // Given
        val tested = getTestedService()
        val streamId = UUID.randomUUID().toString()

        tested.updateAnalyticsMetadata(
            telemetry = IntruderDetectionTelemetry(
                streamId = streamId,
                timestamp = OffsetDateTime.now(),
                intruders = emptyList(),
                numberOfPeopleOnFrame = Random.nextInt(5..10)
            ),
            smoothingResult = IntruderDetectionSmoothingResult(Random.nextFloat(), Random.nextFloat()),
            eventingSettings = createSampleEventingSettingsDTO()
        )

        // When
        tested.removeStreamAnalyticsMetadata(streamId)

        // Then
        assertThrows<MetadataNotFoundException> {
            tested.getAnalyticsMetadata(
                streamId,
                AnalyticsType.IntruderDetection
            )
        }
    }

    private fun intruderDetectionUpdateSource() =
        IntruderDetectionMetadataServiceTestSources.intruderDetectionUpdateSource()
}
