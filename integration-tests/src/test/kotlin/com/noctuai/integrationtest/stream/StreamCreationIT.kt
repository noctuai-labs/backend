package com.noctuai.integrationtest.stream

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.createDefaultAnalyticsSettings
import com.noctuai.integrationtest.collection.createExpectedKafkaAnalyticControlRequest
import com.noctuai.integrationtest.collection.createRandomStreamTag
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.collection.toBasicVpaStreamData
import com.noctuai.integrationtest.mocks.StreamerServerMocks.verifyStreamerAddNewStreamRequest
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.assertProperAnalyticControlRequestSent
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.StreamTagRepository
import com.noctuai.standalone.service.extensions.toModel
import com.noctuai.standalone.webapp.extensions.toResponseModel
import generated.com.noctuai.standalone.webapp.model.StreamStatus
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = SUPPORTED_ANALYTICS_TYPES.map { it.toAnalyticsLicenseDTO(count = 1) }
)

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class StreamCreationIT(
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val streamRepository: StreamRepository,
    private val streamTagRepository: StreamTagRepository,
    consumerFactory: TestKafkaConsumerFactory,
    kafkaProducerTopics: KafkaProducerTopics,
    @Value("\${application.rtsp-streamer.api.rtsp-url}") private val restreamerUrl: String,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    private val kafkaConsumer =
        consumerFactory.createVPAConsumer<AnalyticControlRequest>(kafkaProducerTopics.vpaAnalyticControlRequest)

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should properly add stream with assigned tags, without any analytics selected`() {
        // Given
        val tagsToAssign = List(4) { createRandomStreamTag() }.run(streamTagRepository::saveAll)
        val expectedTagsInResponse = tagsToAssign.map { it.toModel().toResponseModel() }
        val streamName = RandomStringUtils.randomAlphanumeric(20)
        val streamUrl = RandomStringUtils.randomAlphabetic(20)
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(emptyList())

        // When
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = streamName,
            streamUrl = streamUrl,
            selectedAnalytics = emptyList(),
            assignedTagsIds = tagsToAssign.map { it.id }
        )
        val basicVpaStreamData = streamResponse.toBasicVpaStreamData(restreamerUrl)
        val expectedAnalyticControlRequest = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBox.id,
            expectedSettings = emptyMap()
        )

        // Then
        with(streamResponse) {
            assertThat(name).isEqualTo(streamName)
            assertThat(url).isEqualTo(streamUrl)
            assertThat(status).isEqualTo(StreamStatus.CONNECTING)
            assertThat(enabledAnalytics).isEmpty()
            assertThat(assignedTags).containsExactlyInAnyOrderElementsOf(expectedTagsInResponse)
        }
        val streamFromDB = streamRepository.findByIdWithAnalyticsAndTags(streamResponse.id)!!
        with(streamFromDB) {
            assertThat(url).isEqualTo(streamUrl)
            assertThat(name).isEqualTo(streamName)
            assertThat(analytics).isEmpty()
            assertThat(tags).containsExactlyInAnyOrderElementsOf(tagsToAssign)
            verifyStreamerAddNewStreamRequest(streamResponse.vpaStreamId)
        }
        assertProperAnalyticControlRequestSent(
            vpaStreamId = streamResponse.vpaStreamId,
            kafkaConsumer = kafkaConsumer,
            expectedAnalyticControlRequest = expectedAnalyticControlRequest
        )
    }

    @Test
    fun `should properly add stream with all supported analytics and multiple tags on single rest call`() {
        // Given
        val tagsToAssign = List(4) { createRandomStreamTag() }.run(streamTagRepository::saveAll)
        val streamName = RandomStringUtils.randomAlphanumeric(20)
        val streamUrl = RandomStringUtils.randomAlphabetic(20)
        val selectedAnalytics = licenseDTO.assignedAnalytics.map { AnalyticsType.valueOf(it.type) }
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(selectedAnalytics)

        // When
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = streamName,
            streamUrl = streamUrl,
            selectedAnalytics = selectedAnalytics,
            assignedTagsIds = tagsToAssign.map { it.id }
        )
        val expectedAnalyticControlRequest = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = streamResponse.toBasicVpaStreamData(restreamerUrl),
            vpaBoxId = vpaBox.id,
            expectedSettings = selectedAnalytics.associateWith { createDefaultAnalyticsSettings(it) }
        )

        // Then
        val streamFromDB = streamRepository.findByIdWithAnalyticsAndTags(streamResponse.id)!!
        with(streamFromDB) {
            assertThat(url).isEqualTo(streamUrl)
            assertThat(name).isEqualTo(streamName)
            assertThat(analytics.map { it.type }).containsExactlyInAnyOrderElementsOf(selectedAnalytics)
            assertThat(analytics).allMatch { it.enabled }
            assertThat(tags).containsExactlyInAnyOrderElementsOf(tagsToAssign)
            verifyStreamerAddNewStreamRequest(streamResponse.vpaStreamId)
        }
        assertProperAnalyticControlRequestSent(
            vpaStreamId = streamResponse.vpaStreamId,
            kafkaConsumer = kafkaConsumer,
            expectedAnalyticControlRequest = expectedAnalyticControlRequest
        )
    }
}
