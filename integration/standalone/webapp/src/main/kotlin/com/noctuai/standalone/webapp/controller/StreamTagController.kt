package com.noctuai.standalone.webapp.controller

import com.noctuai.standalone.service.service.tag.StreamTagService
import com.noctuai.standalone.webapp.extensions.noContentResponseEntity
import com.noctuai.standalone.webapp.extensions.toModel
import com.noctuai.standalone.webapp.extensions.toResponseEntity
import com.noctuai.standalone.webapp.extensions.toResponseModel
import generated.com.noctuai.standalone.webapp.api.TagsApi
import generated.com.noctuai.standalone.webapp.model.AllStreamTagsResponse
import generated.com.noctuai.standalone.webapp.model.CreateStreamTagRequest
import generated.com.noctuai.standalone.webapp.model.StreamTagDetailedResponse
import generated.com.noctuai.standalone.webapp.model.StreamTagResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamTagRequest
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class StreamTagController(
    private val streamTagService: StreamTagService
) : TagsApi {
    private val logger = KotlinLogging.logger { }

    override fun createTag(createStreamTagRequest: CreateStreamTagRequest): ResponseEntity<StreamTagResponse> {
        logger.info { "Received request to create new stream tag: $createStreamTagRequest" }
        val persistedStreamTag = streamTagService.createStreamTag(createStreamTagRequest.toModel())
        return persistedStreamTag
            .toResponseModel()
            .toResponseEntity(HttpStatus.CREATED)
    }

    override fun deleteTag(tagId: UUID): ResponseEntity<Unit> {
        logger.info { "Received request to delete tag with ID $tagId" }
        streamTagService.deleteTag(tagId)
        return noContentResponseEntity()
    }

    override fun getAllTags(): ResponseEntity<AllStreamTagsResponse> {
        logger.info { "Received request to retrieve detailed view of all stream tags" }
        return streamTagService.getAllStreamTags()
            .map { it.toResponseModel() }
            .run(::AllStreamTagsResponse)
            .toResponseEntity()
    }

    override fun getTag(tagId: UUID): ResponseEntity<StreamTagDetailedResponse> {
        logger.info { "Received request to retrieve detailed view of stream tag with ID $tagId" }
        return streamTagService.getDetailedStreamTag(tagId)
            .toResponseModel()
            .toResponseEntity()
    }

    override fun updateTag(tagId: UUID, updateStreamTagRequest: UpdateStreamTagRequest): ResponseEntity<Unit> {
        logger.info { "Received request to update stream tag with ID $tagId with new details: $updateStreamTagRequest" }
        streamTagService.updateStreamTag(tagId, updateStreamTagRequest.toModel())
        return noContentResponseEntity()
    }
}
