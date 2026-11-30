package com.noctuai.integrationtest.metadata

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.ExceptionDTO
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.pollInterval
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.createFlareInspectionTelemetriesWithFixedResult
import com.noctuai.integrationtest.collection.createRandomFlareInspectionValueDTO
import com.noctuai.integrationtest.collection.createRandomStream
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.LicenseSkippingSetup
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.extractingBody
import com.noctuai.integrationtest.util.kafka.TestVpaKafkaTemplate
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.webapp.model.FlareInspectionMetadataDTO
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val GET_FLARE_INSPECTION_METADATA_ENDPOINT =
    "/stream/{streamId}/analytics/${AnalyticsType.FlareInspection.name}/metadata"

class FlareInspectionMetadataIT(
    private val streamRepository: StreamRepository,
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository,
    private val testVpaKafkaTemplate: TestVpaKafkaTemplate,
    private val licenseSkippingSetup: LicenseSkippingSetup,
    private val streamVpaIdCache: StreamVpaIdCache,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup) {

    @Test
    fun `should properly process flare inspection telemetry and retrieve calculated metadata on REST call`() {
        // Given
        val stream = createRandomStream()
        val streamId = stream.id
        licenseSkippingSetup.mockAnalyticsForStream(streamId, AnalyticsType.FlareInspection)
        val deadTimeSeconds = 5
        prepareForProcessingMetadata(stream, deadTimeSeconds)
        val fixedFlareInspectionValue = createRandomFlareInspectionValueDTO()
        val initialTimestamp = OffsetDateTime.now()
        val vpaStreamId = streamVpaIdCache.updateVpaStreamIdMapping(streamId)
        val telemetries = createFlareInspectionTelemetriesWithFixedResult(
            numberOfTelemetries = deadTimeSeconds + 1,
            streamId = stream.id,
            vpaStreamId = vpaStreamId,
            fixedFlareInspectionValue = fixedFlareInspectionValue,
            initialTimestamp = initialTimestamp
        )
        val expectedMetadataResponse = fixedFlareInspectionValue.toExpectedMetadataResponse()

        // When
        telemetries.forEach {
            testVpaKafkaTemplate.sendTelemetryEvent(it)
        }

        // Then
        await.atMost(10.seconds).pollInterval(200.milliseconds).untilCompleted {
            assertExpectedMetadataResponseOnRestCall(streamId, expectedMetadataResponse)
        }
    }

    @Test
    fun `should return bad request when querying non-existent metadata`() {
        val nonExistingStreamId = UUID.randomUUID().toString()
        Given {
            contentType(ContentType.JSON)
        } When {
            get(GET_FLARE_INSPECTION_METADATA_ENDPOINT, mapOf("streamId" to nonExistingStreamId))
        } Then {
            status(HttpStatus.NOT_FOUND)
            extractingBody<ExceptionDTO> {
                assertThat(it.description).contains("metadata not found")
            }
        }
    }

    private fun assertExpectedMetadataResponseOnRestCall(
        streamId: String,
        expectedMetadataResponse: FlareInspectionMetadataDTO
    ) {
        val metadataResponse = RestCalls.getAnalyticsMetadata<FlareInspectionMetadataDTO>(
            streamId = streamId,
            analyticsType = AnalyticsType.FlareInspection
        )
        assertThat(metadataResponse).isEqualTo(expectedMetadataResponse)
    }

    private fun TelemetryFlareInspectionValueDTO.toExpectedMetadataResponse() =
        FlareInspectionMetadataDTO(
            numberOfZones = monitoringZones.size,
            numberOfZonesWithFire = monitoringZones
                .count { it.value.fire.status == TelemetryFlareInspectionFireSmokeStatus.DETECTED },
            numberOfZonesWithSmoke = monitoringZones
                .count { it.value.smoke.status == TelemetryFlareInspectionFireSmokeStatus.DETECTED }
        )

    private fun prepareForProcessingMetadata(stream: Stream, delayTimeSeconds: Int) {
        streamRepository.save(stream)
        analyticsEventingSettingsRepository.save(
            createSampleFlareInspectionAnalyticsSettings(stream.id, delayTimeSeconds)
        )
    }

    private fun createSampleFlareInspectionAnalyticsSettings(streamId: String, delayTimeSeconds: Int) =
        AnalyticsEventingSettings(
            id = AnalyticsEventingSettingsId(streamId = streamId, analyticsType = AnalyticsType.FlareInspection),
            minEventSeconds = delayTimeSeconds
        )
}
