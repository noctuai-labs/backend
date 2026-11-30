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
import com.noctuai.integrationtest.mocks.StreamerServerMocks.verifyStreamerRemoveStreamRequest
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
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.StreamTagRepository
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamRequest
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = SUPPORTED_ANALYTICS_TYPES.map { it.toAnalyticsLicenseDTO(count = 1) }
)

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class StreamUpdateIT(
    private val streamTagRepository: StreamTagRepository,
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val streamRepository: StreamRepository,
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
    fun `should properly update existing stream's connection details`() {
        // Given
        val (selectedAnalytics, creationResponse, vpaBoxId) = createSampleStreamWithRandomAnalyticsAndTags()
        val updateRequest = UpdateStreamRequest(
            name = "newName",
            url = "newStreamUrl",
            password = "testPassword@1234"
        )

        // When
        val updateResponse = simpleStreamCreationSetup.setupStreamMocksAndUpdateStreamOnRestCall(
            updateStreamRequest = updateRequest,
            streamId = creationResponse.id
        )
        val expectedStreamUpdateAnalyticControlRequest = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = updateResponse.toBasicVpaStreamData(restreamerUrl),
            vpaBoxId = vpaBoxId,
            expectedSettings = selectedAnalytics.associateWith { createDefaultAnalyticsSettings(it) }
        )

        // Then
        val streamFromDB = streamRepository.findByIdWithAnalyticsAndTags(creationResponse.id)!!
        with(streamFromDB) {
            assertThat(url).isEqualTo(updateRequest.url)
            assertThat(name).isEqualTo(updateRequest.name)
            assertThat(password).isEqualTo(updateRequest.password)
            assertThat(analytics.map { it.type }).containsExactlyInAnyOrderElementsOf(selectedAnalytics)
            assertThat(analytics).allMatch { it.enabled }
            assertThat(creationResponse.vpaStreamId).isNotEqualTo(updateResponse.vpaStreamId)
            verifyStreamerRemoveStreamRequest(creationResponse.vpaStreamId)
            verifyStreamerAddNewStreamRequest(updateResponse.vpaStreamId)
        }

        assertProperAnalyticControlRequestSent(
            vpaStreamId = updateResponse.vpaStreamId,
            kafkaConsumer = kafkaConsumer,
            expectedAnalyticControlRequest = expectedStreamUpdateAnalyticControlRequest,
            expectedRequestForBoxSentCount = 2
        )
    }

    @Test
    fun `should properly update existing stream's name and tags without VPA and Restreamer communication`() {
        // Given
        val (_, creationResponse, vpaBoxId) = createSampleStreamWithRandomAnalyticsAndTags()
        val initialTagIds = creationResponse.assignedTags.map { it.id }
        val tagIdsForRemoval = creationResponse.assignedTags.shuffled().take(2).map { it.id }
        val tagIdsToBeAdded = List(Random.nextInt(3..5)) {
            createRandomStreamTag()
        }.run(streamTagRepository::saveAll).map { it.id }
        val expectedTagIdsAfterUpdate = (initialTagIds - tagIdsForRemoval + tagIdsToBeAdded).toSet()

        val updateRequest = UpdateStreamRequest(
            name = "new stream name",
            url = creationResponse.url,
            removedTagsIds = tagIdsForRemoval,
            newTagsIds = tagIdsToBeAdded
        )

        // When
        val updateResponse = simpleStreamCreationSetup.setupStreamMocksAndUpdateStreamOnRestCall(
            updateStreamRequest = updateRequest,
            streamId = creationResponse.id
        )

        // Then
        assertNoVpaAndRestreamerCommunicationOnUpdate(updateResponse, creationResponse, vpaBoxId)

        val streamFromDB = streamRepository.findByIdWithAnalyticsAndTags(creationResponse.id)!!
        with(streamFromDB) {
            assertThat(name).isEqualTo(updateRequest.name)
            assertStreamTagsProperlyUpdated(expectedTagIdsAfterUpdate)
        }
    }

    private fun Stream.assertStreamTagsProperlyUpdated(expectedTagIdsAfterUpdate: Set<UUID>) {
        val tagIdsAfterUpdate = tags.map { it.id }
        assertThat(tagIdsAfterUpdate).containsExactlyInAnyOrderElementsOf(expectedTagIdsAfterUpdate)

        val allTagsAfterUpdate = streamTagRepository.findAllWithStreamsSortedByCreatedAt()
        val (tagsRelatedToStreamAfterUpdate, tagsNotRelatedToStreamAfterUpdate) = allTagsAfterUpdate
            .partition { it.id in expectedTagIdsAfterUpdate }

        assertThat(tagsRelatedToStreamAfterUpdate).allMatch { this in it.streams }
        assertThat(tagsNotRelatedToStreamAfterUpdate).noneMatch { this in it.streams }
    }

    private fun assertNoVpaAndRestreamerCommunicationOnUpdate(
        updateResponse: StreamResponse,
        creationResponse: StreamResponse,
        vpaBoxId: UUID
    ) {
        assertThat(updateResponse.vpaStreamId).isEqualTo(creationResponse.vpaStreamId)
        verifyStreamerAddNewStreamRequest(creationResponse.vpaStreamId)
        verifyStreamerRemoveStreamRequest(creationResponse.vpaStreamId, count = 0)
        val sentRequests = kafkaConsumer.getUpdatedRecords(2.seconds).filter { it.appId == vpaBoxId }
        assertThat(sentRequests).singleElement()
    }

    private fun createSampleStreamWithRandomAnalyticsAndTags(): StreamCreationData {
        val tags = List(Random.nextInt(3..6)) {
            createRandomStreamTag()
        }.run(streamTagRepository::saveAll)
        val streamName = RandomStringUtils.randomAlphanumeric(20)
        val streamUrl = RandomStringUtils.randomAlphabetic(20)
        val selectedAnalytics = licenseDTO.assignedAnalytics
            .map { AnalyticsType.valueOf(it.type) }
            .shuffled()
            .take(3)
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(selectedAnalytics)

        val creationResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = streamName,
            streamUrl = streamUrl,
            selectedAnalytics = selectedAnalytics,
            assignedTagsIds = tags.map { it.id }
        )

        return StreamCreationData(
            enabledAnalytics = selectedAnalytics,
            creationResponse = creationResponse,
            vpaBoxId = vpaBox.id
        )
    }

    private data class StreamCreationData(
        val enabledAnalytics: List<AnalyticsType>,
        val creationResponse: StreamResponse,
        val vpaBoxId: UUID
    )
}
