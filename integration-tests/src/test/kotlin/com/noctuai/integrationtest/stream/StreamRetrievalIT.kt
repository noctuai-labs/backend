package com.noctuai.integrationtest.stream

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.asyncMap
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.createRandomStreamTag
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.LicenseSkippingSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.persistence.model.StreamTag
import com.noctuai.persistence.repository.StreamTagRepository
import com.noctuai.standalone.service.extensions.toModel
import com.noctuai.standalone.webapp.extensions.toApiModel
import com.noctuai.standalone.webapp.extensions.toResponseModel
import generated.com.noctuai.standalone.webapp.model.NewStreamRequest
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.StreamStatus
import generated.com.noctuai.standalone.webapp.model.StreamTagResponse
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import kotlinx.coroutines.test.runTest
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt

@Import(SimpleStreamCreationSetup::class, LicenseSkippingSetup::class)
class StreamRetrievalIT(
    private val licenseSkippingSetup: LicenseSkippingSetup,
    private val streamTagRepository: StreamTagRepository,
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    @BeforeEach
    fun mockAvailableAnalytics() {
        simpleStreamCreationSetup.prepareVpaBox(AnalyticsType.entries)
        licenseSkippingSetup.mockAvailableAnalytics(AnalyticsType.entries)
    }

    @Test
    fun `should properly retrieve stream without tags and analytics enabled on GET call`() {
        // Given
        val createStreamRequest = createRandomBlankStreamRequest()
        val createStreamResponse =
            simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(createStreamRequest)
        val expectedGetResponse = createExpectedGetStreamResponse(
            newStreamRequest = createStreamRequest,
            streamId = createStreamResponse.id,
            vpaStreamId = createStreamResponse.vpaStreamId,
            assignedTags = emptyList()
        )

        // When
        val getResponse = RestCalls.getStream(createStreamResponse.id)

        // Then
        assertThat(expectedGetResponse)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .isEqualTo(getResponse)
    }

    @Test
    fun `should properly retrieve stream with tags and enabled analytics on GET by id call`() = runTest {
        // Given
        val tagsById = List(10) { createRandomStreamTag() }
            .run(streamTagRepository::saveAll)
            .associateBy { it.id }

        val newStreamRequestsToResponses = List(Random.nextInt(3..5)) {
            createRandomStreamRequest(tagsToShuffleFrom = tagsById.values)
        }.asyncMap { it to simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(it) }

        val (chosenStreamRequest, chosenStreamResponse) = newStreamRequestsToResponses.random()
        val expectedGetResponse = createExpectedGetStreamResponse(
            newStreamRequest = chosenStreamRequest,
            streamId = chosenStreamResponse.id,
            vpaStreamId = chosenStreamResponse.vpaStreamId,
            assignedTags = chosenStreamRequest.assignedTagsIds.map { tagsById[it]!!.toModel().toResponseModel() }
        )

        // When
        val streamResponse = RestCalls.getStream(chosenStreamResponse.id)

        // Then
        assertThat(streamResponse)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .isEqualTo(expectedGetResponse)
    }

    @Test
    fun `should return 404 when querying for non-existing stream`() {
        // Given
        val streamId = UUID.randomUUID().toString()

        // Expect
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/stream/$streamId")
        } Then {
            status(HttpStatus.NOT_FOUND)
        }
    }

    @Test
    fun `should return empty list when querying for all streams when no streams are present`() {
        // When
        val getAllStreamsResponse = RestCalls.getAllStreams()

        // Then
        assertThat(getAllStreamsResponse).isEmpty()
    }

    @Test
    fun `should properly retrieve all streams with assigned tags and enabled analytics on GET all call`() = runTest {
        // Given
        val tagsById = List(10) { createRandomStreamTag() }
            .run(streamTagRepository::saveAll)
            .associateBy { it.id }

        val newStreamRequestsToResponses = List(Random.nextInt(3..5)) {
            createRandomStreamRequest(tagsToShuffleFrom = tagsById.values)
        }.asyncMap { it to simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(it) }

        val expectedGetAllResponse = newStreamRequestsToResponses.map { (request, response) ->
            createExpectedGetStreamResponse(
                newStreamRequest = request,
                streamId = response.id,
                vpaStreamId = response.vpaStreamId,
                assignedTags = request.assignedTagsIds.map { tagsById[it]!!.toModel().toResponseModel() }
            )
        }

        // When
        val streamResponse = RestCalls.getAllStreams()

        // Then
        assertThat(streamResponse)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .isEqualTo(expectedGetAllResponse)
    }

    private fun createRandomBlankStreamRequest() = NewStreamRequest(
        name = RandomStringUtils.randomAlphabetic(20),
        url = RandomStringUtils.randomAlphanumeric(20),
        selectedAnalytics = emptyList(),
        assignedTagsIds = emptyList()
    )

    private fun createRandomStreamRequest(tagsToShuffleFrom: Iterable<StreamTag>) =
        NewStreamRequest(
            name = RandomStringUtils.randomAlphanumeric(20),
            url = RandomStringUtils.randomAlphanumeric(20),
            selectedAnalytics = SUPPORTED_ANALYTICS_TYPES.shuffled()
                .take(Random.nextInt(3..5)).map { it.toApiModel() },
            assignedTagsIds = tagsToShuffleFrom.shuffled().take(Random.nextInt(1..5)).map { it.id }
        )

    private fun createExpectedGetStreamResponse(
        newStreamRequest: NewStreamRequest,
        streamId: String,
        vpaStreamId: String,
        assignedTags: List<StreamTagResponse>
    ) = StreamResponse(
        id = streamId,
        vpaStreamId = vpaStreamId,
        name = newStreamRequest.name,
        url = newStreamRequest.url,
        passwordExists = !newStreamRequest.password.isNullOrBlank(),
        status = StreamStatus.CONNECTING,
        enabledAnalytics = newStreamRequest.selectedAnalytics,
        assignedTags = assignedTags
    )
}
