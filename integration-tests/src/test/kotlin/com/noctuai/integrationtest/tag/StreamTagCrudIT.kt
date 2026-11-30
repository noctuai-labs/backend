package com.noctuai.integrationtest.tag

import com.noctuai.integrationtest.collection.createRandomStream
import com.noctuai.integrationtest.collection.createRandomStreamTag
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.StreamTag
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.StreamTagRepository
import generated.com.noctuai.standalone.webapp.model.AllStreamTagsResponse
import generated.com.noctuai.standalone.webapp.model.CreateStreamTagRequest
import generated.com.noctuai.standalone.webapp.model.StreamTagDetailedResponse
import generated.com.noctuai.standalone.webapp.model.StreamTagResponse
import generated.com.noctuai.standalone.webapp.model.TaggedStream
import generated.com.noctuai.standalone.webapp.model.UpdateStreamTagRequest
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt

class StreamTagCrudIT(
    private val streamTagRepository: StreamTagRepository,
    private val streamRepository: StreamRepository,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup) {

    @Nested
    inner class PositiveScenarios {
        @Test
        fun `should properly retrieve detailed view of existing tag on GET call`() {
            // Given
            val existingTag = createRandomStreamTag().run(streamTagRepository::save)

            val taggedStreams = List(Random.nextInt(2..5)) {
                createRandomStream().apply { addTag(existingTag) }
            }.run(streamRepository::saveAll)

            val expectedStreamTagResponse = createExpectedDetailedStreamTagResponse(existingTag, taggedStreams)

            // When
            val streamTagResponse = RestCalls.getStreamTag(existingTag.id)

            // Then
            assertThat(streamTagResponse)
                .usingRecursiveComparison()
                .ignoringCollectionOrderInFields(StreamTagDetailedResponse::taggedStreams.name)
                .isEqualTo(expectedStreamTagResponse)
        }

        @Test
        fun `should properly retrieve simple view of all stream tags on GET all call`() {
            // Given
            val existingTags = List(Random.nextInt(2..20)) {
                createRandomStreamTag()
            }.run(streamTagRepository::saveAll)

            val tagsToTaggedStreams = existingTags.associateWith { tag ->
                List(Random.nextInt(1..5)) { createRandomStream().apply { addTag(tag) } }
            }.also { streamRepository.saveAll(it.values.flatten()) }

            val expectedGetAllResponse = tagsToTaggedStreams
                .map { (tag, streams) -> createExpectedDetailedStreamTagResponse(tag, streams) }
                .run(::AllStreamTagsResponse)

            // When
            val getAllStreamTagsResponse = RestCalls.getAllStreamTags()

            // Then
            assertThat(getAllStreamTagsResponse)
                .usingRecursiveComparison()
                .ignoringCollectionOrder()
                .isEqualTo(expectedGetAllResponse)
        }

        @Test
        fun `should properly create new stream tag on POST call`() {
            // Given
            val createTagRequest = CreateStreamTagRequest(
                name = RandomStringUtils.randomAlphabetic(20),
                description = RandomStringUtils.randomAlphanumeric(20)
            )

            fun expectedStreamTagResponse(id: UUID) = StreamTagResponse(
                id = id,
                name = createTagRequest.name,
                description = createTagRequest.description
            )

            // When
            val createStreamTagResponse = RestCalls.createStreamTag(createTagRequest)

            // Then
            val streamTagFromDB = streamTagRepository.findAll().single()
            with(streamTagFromDB) {
                assertThat(name).isEqualTo(createTagRequest.name)
                assertThat(description).isEqualTo(createTagRequest.description)
            }
            assertThat(createStreamTagResponse).isEqualTo(expectedStreamTagResponse(streamTagFromDB.id))
        }

        @ParameterizedTest
        @MethodSource("streamTagUpdateSource")
        fun `should properly update existing stream tag on PUT call`(updateMapping: (StreamTag) -> UpdateStreamTagRequest) {
            // Given
            val existingStreamTag = createRandomStreamTag().run(streamTagRepository::save)
            val updateStreamTagRequest = updateMapping(existingStreamTag)

            // When
            RestCalls.updateStreamTag(existingStreamTag.id, updateStreamTagRequest)

            // Then
            val streamTagFromDB = streamTagRepository.findByIdOrNull(existingStreamTag.id)!!
            with(streamTagFromDB) {
                assertThat(name).isEqualTo(updateStreamTagRequest.name)
                assertThat(description).isEqualTo(updateStreamTagRequest.description)
            }
        }

        @Test
        fun `should properly delete existing stream tag on DELETE call`() {
            val existingTagToBeDeleted = createRandomStreamTag()
            val otherExistingTags = List(10) { createRandomStreamTag() }
            streamTagRepository.saveAll(otherExistingTags + existingTagToBeDeleted)

            val nonAffectedTaggedStreams = List(Random.nextInt(2..5)) {
                createRandomStream().apply {
                    otherExistingTags.shuffled()
                        .take(Random.nextInt(3..5))
                        .forEach { addTag(it) }
                }
            }
            val affectedTaggedStreamsById = List(Random.nextInt(2..5)) {
                createRandomStream().apply {
                    otherExistingTags.shuffled()
                        .take(Random.nextInt(3..5))
                        .forEach { addTag(it) }
                    addTag(existingTagToBeDeleted)
                }
            }.associateBy { it.id }
            streamRepository.saveAll(nonAffectedTaggedStreams + affectedTaggedStreamsById.values)

            // When
            RestCalls.deleteStreamTag(existingTagToBeDeleted.id)

            // Then
            val allTagsFromDB = streamTagRepository.findAll()
            assertThat(allTagsFromDB).doesNotContain(existingTagToBeDeleted)
            val affectedStreamsFromDB = streamRepository.findAllByIdInWithTags(affectedTaggedStreamsById.keys)
            assertThat(affectedStreamsFromDB).allMatch {
                it.tags == affectedTaggedStreamsById[it.id]!!.tags - existingTagToBeDeleted
            }
        }

        private fun streamTagUpdateSource(): List<Named<(StreamTag) -> UpdateStreamTagRequest>> = listOf(
            Named.named(
                "Updated description only"
            ) { tag -> UpdateStreamTagRequest(name = tag.name, description = "New Stream Tag description") },
            Named.named(
                "Updated both name and description"
            ) { UpdateStreamTagRequest(name = "NewStreamTagName", description = "New Stream Tag description") },
            Named.named(
                "No fields updated"
            ) { tag -> UpdateStreamTagRequest(name = tag.name, description = tag.description) }
        )
    }

    @Nested
    inner class NegativeScenarios {

        @Test
        fun `should return 404 NOT_FOUND when querying stream tag with non-existing ID`() {
            // Given
            val nonExistingId = UUID.randomUUID()

            // Expect
            Given {
                contentType(ContentType.JSON)
            } When {
                get("/tags/$nonExistingId")
            } Then {
                status(HttpStatus.NOT_FOUND)
            }
        }

        @Test
        fun `should return BAD_REQUEST when trying to create stream tag with non-unique name`() {
            // Given
            val existingStreamTag = createRandomStreamTag().run(streamTagRepository::save)
            val createStreamTagRequest = CreateStreamTagRequest(
                name = existingStreamTag.name,
                description = RandomStringUtils.randomAlphanumeric(30)
            )

            // Expect
            Given {
                contentType(ContentType.JSON)
                body(createStreamTagRequest)
            } When {
                post("/tags")
            } Then {
                status(HttpStatus.BAD_REQUEST)
            }
        }

        @Test
        fun `should return BAD_REQUEST when trying to update stream tag with non-unique name`() {
            // Given
            val streamTagToUpdate = createRandomStreamTag().run(streamTagRepository::save)
            val otherExistingStreamTags = List(10) {
                createRandomStreamTag()
            }.run(streamTagRepository::saveAll)

            val createStreamTagRequest = CreateStreamTagRequest(
                name = otherExistingStreamTags.random().name,
                description = RandomStringUtils.randomAlphanumeric(30)
            )

            // Expect
            Given {
                contentType(ContentType.JSON)
                body(createStreamTagRequest)
            } When {
                put("/tags/${streamTagToUpdate.id}")
            } Then {
                status(HttpStatus.BAD_REQUEST)
            }
        }

        @Test
        fun `should return 404 NOT_FOUND when trying to update stream tag with non-existing ID`() {
            // Given
            val nonExistingId = UUID.randomUUID()
            val createStreamTagRequest = CreateStreamTagRequest(
                name = RandomStringUtils.randomAlphabetic(20),
                description = RandomStringUtils.randomAlphanumeric(30)
            )

            // Expect
            Given {
                contentType(ContentType.JSON)
                body(createStreamTagRequest)
            } When {
                put("/tags/$nonExistingId")
            } Then {
                status(HttpStatus.NOT_FOUND)
            }
        }
    }

    private fun createExpectedDetailedStreamTagResponse(
        tag: StreamTag,
        streams: List<Stream>
    ) = StreamTagDetailedResponse(
        id = tag.id,
        name = tag.name,
        description = tag.description,
        taggedStreams = streams.map { TaggedStream(streamId = it.id, streamName = it.name) }
    )
}
