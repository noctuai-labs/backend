package com.noctuai.standalone.webapp.controller

import com.noctuai.standalone.service.service.stream.StreamService
import com.noctuai.standalone.webapp.extensions.noContentResponseEntity
import com.noctuai.standalone.webapp.extensions.toModel
import com.noctuai.standalone.webapp.extensions.toResponseEntity
import com.noctuai.standalone.webapp.extensions.toResponseModel
import generated.com.noctuai.standalone.webapp.api.StreamApi
import generated.com.noctuai.standalone.webapp.model.NewStreamRequest
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamRequest
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController

@RestController
class StreamController(private val streamService: StreamService) : StreamApi {
    private val logger = KotlinLogging.logger { }

    override fun addStream(newStreamRequest: NewStreamRequest): ResponseEntity<StreamResponse> {
        logger.info { "Received request to add new stream with name ${newStreamRequest.name}" }
        return streamService.addStream(newStreamRequest.toModel())
            .toResponseModel()
            .toResponseEntity()
    }

    override fun deleteStream(streamId: String): ResponseEntity<Unit> {
        logger.info { "Received request to remove stream with ID $streamId" }
        streamService.removeStream(streamId)
        return noContentResponseEntity()
    }

    override fun getStream(streamId: String): ResponseEntity<StreamResponse> {
        logger.info { "Received request to retrieve stream with ID $streamId" }
        return streamService.getStream(streamId)
            .toResponseModel()
            .toResponseEntity()
    }

    override fun updateStream(
        streamId: String,
        updateStreamRequest: UpdateStreamRequest
    ): ResponseEntity<StreamResponse> {
        logger.info { "Received request to update stream with ID $streamId" }
        return streamService.updateStream(updateStreamRequest.toModel(streamId))
            .toResponseModel()
            .toResponseEntity()
    }

    override fun getStreams(): ResponseEntity<List<StreamResponse>> {
        logger.info { "Received request to retrieve all streams" }
        return streamService.listStreams()
            .map { it.toResponseModel() }
            .toResponseEntity()
    }
}
