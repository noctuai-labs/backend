package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.isInstanceOf
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.collection.createFireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FireSmokeMetadata
import com.noctuai.eventprocessor.model.metadata.FireSmokeStates
import com.noctuai.eventprocessor.model.metadata.SingleFrameConfidences
import com.noctuai.eventprocessor.sources.FireSmokeMetadataServiceTestSources
import com.noctuai.eventprocessor.sources.FireSmokeMetadataServiceTestSources.FireSmokeMetadataSource
import io.mockk.clearAllMocks
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.util.UUID

@TestInstance(Lifecycle.PER_CLASS)
class FireSmokeMetadataServiceTest {
    private fun getTestedService() = FireSmokeMetadataService()

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @ParameterizedTest
    @MethodSource("fireSmokeUpdateSource")
    fun `should update and return proper metadata for fireSmoke and leave fireSmokeTunnel unchanged after processing telemetries`(
        fireSmokeMetadataSource: FireSmokeMetadataSource
    ) {
        // Given
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = fireSmokeMetadataSource.minEventSeconds,
            nextEventCooldownSeconds = 99
        )
        val tested = getTestedService()

        // When
        fireSmokeMetadataSource.telemetries.forEach { tested.updateAnalyticsMetadata(it, eventingSettings) }
        val fireSmokeResult = tested.getAnalyticsMetadata(
            streamId = fireSmokeMetadataSource.streamId,
            analyticsType = AnalyticsType.FireSmoke
        )
        val fireSmokeTunnelWrappedResult = runCatching {
            tested.getAnalyticsMetadata(
                streamId = fireSmokeMetadataSource.streamId,
                analyticsType = AnalyticsType.FireSmokeTunnel
            )
        }
        // Then
        assertThat(fireSmokeResult).isEqualTo(fireSmokeMetadataSource.expectedMetadataAfterProcessing)
        assertThat(fireSmokeTunnelWrappedResult.exceptionOrNull()).isInstanceOf<MetadataNotFoundException>()
    }

    @ParameterizedTest
    @MethodSource("fireSmokeTunnelUpdateSource")
    fun `should update and return proper metadata for fireSmokeTunnel and leave fireSmoke unchanged after processing telemetries`(
        fireSmokeMetadataSource: FireSmokeMetadataSource
    ) {
        // Given
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = fireSmokeMetadataSource.minEventSeconds,
            nextEventCooldownSeconds = 99
        )
        val tested = getTestedService()

        // When
        fireSmokeMetadataSource.telemetries.forEach { tested.updateAnalyticsMetadata(it, eventingSettings) }
        val fireSmokeTunnelResult = tested.getAnalyticsMetadata(
            streamId = fireSmokeMetadataSource.streamId,
            analyticsType = AnalyticsType.FireSmokeTunnel
        )
        val fireSmokeWrappedResult = runCatching {
            tested.getAnalyticsMetadata(
                streamId = fireSmokeMetadataSource.streamId,
                analyticsType = AnalyticsType.FireSmoke
            )
        }
        // Then
        assertThat(fireSmokeTunnelResult).isEqualTo(fireSmokeMetadataSource.expectedMetadataAfterProcessing)
        assertThat(fireSmokeWrappedResult.exceptionOrNull()).isInstanceOf<MetadataNotFoundException>()
    }

    @Test
    fun `should throw MetadataNotFound when querying for non-existing FireSmoke metadata for stream`() {
        // Given
        val tested = getTestedService()

        // Expect
        assertThrows<MetadataNotFoundException> {
            tested.getAnalyticsMetadata(
                streamId = UUID.randomUUID().toString(),
                analyticsType = AnalyticsType.FireSmokeTunnel
            )
        }
    }

    @Test
    fun `should remove FireSmoke stream metadata successfully`() {
        // Given
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 99, nextEventCooldownSeconds = 99)
        val tested = getTestedService()
        val streamId = UUID.randomUUID().toString()
        val testFireSmokeTelemetry = createFireSmokeTelemetry(
            streamId = streamId,
            analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
            fireStatus = TelemetryFireSmokeStatus.DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED

        )
        tested.updateAnalyticsMetadata(testFireSmokeTelemetry, eventingSettings)

        // When
        tested.removeStreamAnalyticsMetadata(streamId)

        // Then
        assertThrows<MetadataNotFoundException> { tested.getAnalyticsMetadata(streamId, AnalyticsType.FireSmoke) }
    }

    @Test
    fun `should populate previously empty FireSmoke metadata placeholders with initial values`() {
        // Given
        val analyticsType = AnalyticsType.FireSmoke
        val streamIds = List(10) { UUID.randomUUID().toString() }
        val eventingSettings = createSampleEventingSettingsDTO(20, 20)
        val fireSmokeTelemetries = streamIds.map {
            createFireSmokeTelemetry(
                streamId = it,
                analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
                fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED
            )
        }
        val expectedResults = fireSmokeTelemetries.map {
            FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = it.fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = it.smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Inactive,
                    smoke = DeadTimeEventState.Inactive
                )
            )
        }
        val tested = getTestedService()

        // When
        fireSmokeTelemetries.forEach { tested.updateAnalyticsMetadata(it, eventingSettings) }
        val getResults = streamIds.map { tested.getAnalyticsMetadata(it, analyticsType) }

        // Then
        assertThat(getResults).isEqualTo(expectedResults)
    }

    private fun fireSmokeUpdateSource() =
        FireSmokeMetadataServiceTestSources.fireSmokeUpdateSource(analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE)

    private fun fireSmokeTunnelUpdateSource() =
        FireSmokeMetadataServiceTestSources.fireSmokeUpdateSource(analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL)
}
