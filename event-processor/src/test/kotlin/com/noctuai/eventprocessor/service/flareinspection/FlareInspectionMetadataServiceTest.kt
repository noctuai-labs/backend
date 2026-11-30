package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.collection.FlareInspectionFireSmokeValue
import com.noctuai.eventprocessor.collection.FlareInspectionSimpleZone
import com.noctuai.eventprocessor.collection.createFlareInspectionTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FlareInspectionFireSmokeStates
import com.noctuai.eventprocessor.model.metadata.FlareInspectionMetadata
import com.noctuai.eventprocessor.sources.FlareInspectionMetadataSource
import com.noctuai.eventprocessor.sources.FlareInspectionMetadataTestSources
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
class FlareInspectionMetadataServiceTest {
    private fun getTestedService() = FlareInspectionMetadataService()

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should throw MetadataNotFound when querying for non-existing FlareInspection metadata for stream`() {
        // Given
        val tested = getTestedService()

        // Expect
        assertThrows<MetadataNotFoundException> {
            tested.getAnalyticsMetadata(
                streamId = UUID.randomUUID().toString(),
                analyticsType = AnalyticsType.FlareInspection
            )
        }
    }

    @ParameterizedTest
    @MethodSource("flareInspectionMetadataSource")
    fun `should update and return proper metadata for FlareInspection after processing telemetries`(
        flareInspectionMetadataSource: FlareInspectionMetadataSource
    ) {
        // Given
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = flareInspectionMetadataSource.minEventSeconds
        )
        val tested = getTestedService()

        // When
        flareInspectionMetadataSource.telemetries.forEach { tested.updateAnalyticsMetadata(it, eventingSettings) }

        val result = tested.getAnalyticsMetadata(
            streamId = flareInspectionMetadataSource.streamId,
            analyticsType = AnalyticsType.FlareInspection
        )

        // Then
        assertThat(result).isEqualTo(flareInspectionMetadataSource.expectedMetadataAfterProcessing)
    }

    @Test
    fun `should process metadata for different streams independently of each other`() {
        // Given
        val firstStreamId = UUID.randomUUID().toString()
        val secondStreamId = UUID.randomUUID().toString()
        val deadTimeSeconds = 5
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = deadTimeSeconds)

        val initialTimestamp = OffsetDateTime.now()
        val fixedFirstStreamMonitoringZones =
            createFixedStateZones(Random.nextInt(1..20), TelemetryFlareInspectionFireSmokeStatus.DETECTED)
        val fixedSecondStreamMonitoringZones =
            createFixedStateZones(Random.nextInt(1..20), TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED)
        val telemetriesForFirstStream = List(deadTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = firstStreamId,
                timestamp = initialTimestamp.plusSeconds(it.toLong()),
                zones = fixedFirstStreamMonitoringZones
            )
        }

        val telemetriesForSecondStream = List(deadTimeSeconds + 1) {
            createFlareInspectionTelemetry(
                streamId = secondStreamId,
                timestamp = initialTimestamp.plusSeconds(it.toLong()),
                zones = fixedSecondStreamMonitoringZones
            )
        }
        val interchangingTelemetries = telemetriesForFirstStream.zip(telemetriesForSecondStream)
            .flatMap { listOf(it.first, it.second) }
        val expectedResultForFirstStream = createFixedFlareInspectionMetadata(
            zoneIds = fixedFirstStreamMonitoringZones.map { it.zoneId },
            fixedState = DeadTimeEventState.Active
        )
        val expectedResultForSecondStream = createFixedFlareInspectionMetadata(
            zoneIds = fixedSecondStreamMonitoringZones.map { it.zoneId },
            fixedState = DeadTimeEventState.Inactive
        )
        val tested = getTestedService()

        // When
        interchangingTelemetries.forEach { tested.updateAnalyticsMetadata(it, eventingSettings) }

        val resultForFirstStream = tested.getAnalyticsMetadata(firstStreamId, AnalyticsType.FlareInspection)
        val resultForSecondStream = tested.getAnalyticsMetadata(secondStreamId, AnalyticsType.FlareInspection)

        // Then
        assertThat(resultForFirstStream).isEqualTo(expectedResultForFirstStream)
        assertThat(resultForSecondStream).isEqualTo(expectedResultForSecondStream)
    }

    @Test
    fun `should correctly remove stream metadata and throw exception on get`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val tested = getTestedService()
        tested.updateAnalyticsMetadata(
            telemetry = createFlareInspectionTelemetry(
                streamId = streamId,
                timestamp = OffsetDateTime.now(),
                zones = createFixedStateZones(10, TelemetryFlareInspectionFireSmokeStatus.DETECTED)
            ),
            eventingSettings = createSampleEventingSettingsDTO()
        )

        // When
        tested.removeStreamAnalyticsMetadata(streamId)

        // Then
        assertThrows<MetadataNotFoundException> { tested.getAnalyticsMetadata(streamId, AnalyticsType.FlareInspection) }
    }

    private fun flareInspectionMetadataSource() = FlareInspectionMetadataTestSources.flareInspectionMetadataSource()

    private fun createFixedStateZones(numberOfZones: Int, state: TelemetryFlareInspectionFireSmokeStatus) =
        List(numberOfZones) {
            FlareInspectionSimpleZone(
                zoneId = UUID.randomUUID().toString(),
                fire = FlareInspectionFireSmokeValue(state),
                smoke = FlareInspectionFireSmokeValue(state)
            )
        }

    private fun createFixedFlareInspectionMetadata(zoneIds: Collection<String>, fixedState: DeadTimeEventState) =
        FlareInspectionMetadata(
            numberOfZonesForCurrentFrame = zoneIds.size,
            monitoringZoneStates = zoneIds.associateWith { FlareInspectionFireSmokeStates(fixedState, fixedState) }
        )
}
