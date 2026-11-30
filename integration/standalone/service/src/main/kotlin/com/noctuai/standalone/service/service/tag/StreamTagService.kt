package com.noctuai.standalone.service.service.tag

import com.noctuai.commons.utils.copyToList
import com.noctuai.persistence.repository.StreamTagRepository
import com.noctuai.standalone.service.exception.NonUniqueResourceException
import com.noctuai.standalone.service.exception.StreamTagNotFoundException
import com.noctuai.standalone.service.extensions.toDetailedModel
import com.noctuai.standalone.service.extensions.toEntity
import com.noctuai.standalone.service.extensions.toModel
import com.noctuai.standalone.service.extensions.updateWith
import com.noctuai.standalone.service.model.tag.DetailedStreamTagDTO
import com.noctuai.standalone.service.model.tag.PersistedStreamTagDTO
import com.noctuai.standalone.service.model.tag.UpsertStreamTagDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.transaction.Transactional
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class StreamTagService(
    private val streamTagRepository: StreamTagRepository
) {
    private val logger = KotlinLogging.logger { }

    fun getDetailedStreamTag(tagId: UUID): DetailedStreamTagDTO {
        logger.info { "Retrieving detailed with of stream tag with ID $tagId" }
        return streamTagRepository
            .findByIdWithStreams(tagId)
            ?.toDetailedModel()
            ?: throw StreamTagNotFoundException(tagId)
    }

    fun getAllStreamTags(): List<DetailedStreamTagDTO> {
        logger.info { "Retrieving all stream tags from DB" }
        return streamTagRepository
            .findAllWithStreamsSortedByCreatedAt()
            .map { it.toDetailedModel() }
    }

    fun createStreamTag(streamTag: UpsertStreamTagDTO): PersistedStreamTagDTO {
        logger.info { "Creating stream tag with details $streamTag" }
        checkStreamTagNameUniqueness(streamTag.name)
        return streamTag.toEntity()
            .run(streamTagRepository::save)
            .toModel()
    }

    fun updateStreamTag(tagId: UUID, updatedTag: UpsertStreamTagDTO) {
        logger.info { "Updating stream tag [$tagId] with new details: $updatedTag" }
        streamTagRepository.findByIdOrNull(tagId)
            ?.also { if (it.name != updatedTag.name) checkStreamTagNameUniqueness(updatedTag.name) }
            ?.updateWith(updatedTag)
            ?.run(streamTagRepository::save)
            ?: throw StreamTagNotFoundException(tagId)
    }

    @Transactional
    fun deleteTag(tagId: UUID) {
        logger.info { "Deleting stream tag with ID $tagId" }
        streamTagRepository.findByIdDeeplyFetchingStreamsWithTags(tagId)
            ?.apply { streams.copyToList().forEach { it.removeTag(this) } }
            ?.run(streamTagRepository::delete)
    }

    private fun checkStreamTagNameUniqueness(streamTagName: String) {
        if (streamTagRepository.existsByName(streamTagName)) {
            throw NonUniqueResourceException("Stream tag with name $streamTagName already exists")
        }
    }
}
