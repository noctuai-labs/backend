package com.noctuai.integrationtest.stream

import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.asyncList
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.createRandomStreamTag
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.mocks.StreamerServerMocks
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.assertMatchingAnalyticControls
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.StreamTagRepository
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import com.noctuai.standalone.webapp.extensions.toApiModel
import com.noctuai.standalone.webapp.extensions.toModel
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.data.repository.findByIdOrNull
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

private const val ALLOWED_STREAMS_PER_ANALYTICS_COUNT = 10
private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = SUPPORTED_ANALYTICS_TYPES.map {
        it.toAnalyticsLicenseDTO(count = ALLOWED_STREAMS_PER_ANALYTICS_COUNT)
    }
)

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class StreamDeletionIT(
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val streamRepository: StreamRepository,
    private val streamTagRepository: StreamTagRepository,
    private val analyticsRepository: AnalyticsRepository,
    consumerFactory: TestKafkaConsumerFactory,
    kafkaProducerTopics: KafkaProducerTopics,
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
    fun `should properly delete single stream along with all its analytics, properly handling assigned tags`() =
        runTest {
            // Given
            val streamTags = List(10) { createRandomStreamTag() }.run(streamTagRepository::saveAll)
            val analyticsTypes = licenseDTO.toAnalyticLicensesMap().keys
            val vpaBox = simpleStreamCreationSetup.prepareVpaBox(analyticsTypes)
            val totalNumberOfStreams = ALLOWED_STREAMS_PER_ANALYTICS_COUNT / 2

            val allAddedStreamResponses = asyncList(totalNumberOfStreams, Dispatchers.IO) {
                simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
                    streamName = RandomStringUtils.randomAlphabetic(10),
                    streamUrl = RandomStringUtils.randomAlphanumeric(10),
                    selectedAnalytics = analyticsTypes.shuffled().take(Random.nextInt(1..analyticsTypes.size)),
                    assignedTagsIds = streamTags.shuffled().take(Random.nextInt(3..5)).map { it.id }
                )
            }
            val streamToBeDeleted = allAddedStreamResponses.random()
            val affectedTagIds = streamToBeDeleted.assignedTags.map { it.id }
            val expectedRemainingAvailableAnalytics = getExpectedRemainingAvailableAnalytics(
                analyticsTypesForRemovedStream = streamToBeDeleted.enabledAnalytics.map { it.toModel() },
                allAddedStreamResponses = allAddedStreamResponses
            )
            StreamerServerMocks.mockStreamerRemoveStreamRequest(streamToBeDeleted.vpaStreamId)

            // When
            RestCalls.deleteStream(streamToBeDeleted.id)
            val remainingAvailableAnalytics = RestCalls.getRemainingAvailableAnalytics()

            // Then
            assertThat(remainingAvailableAnalytics).isEqualTo(expectedRemainingAvailableAnalytics)
            assertProperAnalyticControlSentOnDeletion(
                numberOfAddedStreams = totalNumberOfStreams,
                vpaStreamIdToBeDeleted = streamToBeDeleted.vpaStreamId,
                vpaBoxId = vpaBox.id
            )
            assertStreamAndAnalyticsNotPresentInDB(streamToBeDeleted.id, analyticsTypes)
            assertStreamNotLinkedToTags(streamToBeDeleted.id, affectedTagIds)
            StreamerServerMocks.verifyStreamerRemoveStreamRequest(streamToBeDeleted.vpaStreamId)
        }

    private fun assertStreamNotLinkedToTags(streamId: String, tagIds: List<UUID>) {
        val tagsAfterStreamRemoval = tagIds.map { streamTagRepository.findByIdWithStreams(it)!! }
        assertThat(tagsAfterStreamRemoval).noneMatch { tag -> streamId in tag.streams.map { it.id } }
    }

    private fun getExpectedRemainingAvailableAnalytics(
        analyticsTypesForRemovedStream: List<AnalyticsType>,
        allAddedStreamResponses: List<StreamResponse>
    ): AvailableAnalyticsDTO =
        licenseDTO
            .toAnalyticLicensesMap()
            .mapValues { (type, count) ->
                val countAfterAddingStreams =
                    count - allAddedStreamResponses.count { type.toApiModel() in it.enabledAnalytics }
                when {
                    type in analyticsTypesForRemovedStream -> countAfterAddingStreams + 1
                    else -> countAfterAddingStreams
                }
            }.run(::AvailableAnalyticsDTO)

    private fun assertProperAnalyticControlSentOnDeletion(
        numberOfAddedStreams: Int,
        vpaStreamIdToBeDeleted: String,
        vpaBoxId: UUID
    ) {
        await.atMost(5.seconds).untilCompleted {
            val messagesForVpaBox =
                kafkaConsumer.getUpdatedRecords(2.seconds).filter { it.appId == vpaBoxId }
            assertThat(messagesForVpaBox).hasSize(numberOfAddedStreams + 1)

            val messageOnAddingLastStream = messagesForVpaBox.maxBy { it.streams.size }
            val expectedMessageOnDeletion = messageOnAddingLastStream.copy(
                streams = messageOnAddingLastStream.streams - vpaStreamIdToBeDeleted
            )
            val actualMessageOnDeletion = messagesForVpaBox.last()

            assertMatchingAnalyticControls(actualMessageOnDeletion, expectedMessageOnDeletion)
        }
    }

    private fun assertStreamAndAnalyticsNotPresentInDB(streamId: String, analyticsTypes: Set<AnalyticsType>) {
        val streamFromDB = streamRepository.findByIdOrNull(streamId)
        assertThat(streamFromDB).isNull()
        val analyticsInDB = analyticsTypes.mapNotNull { analyticsRepository.findByStreamIdAndType(streamId, it) }
        assertThat(analyticsInDB).isEmpty()
    }
}
