package com.noctuai.standalone.webapp.extensions

import com.noctuai.standalone.service.model.tag.DetailedStreamTagDTO
import com.noctuai.standalone.service.model.tag.PersistedStreamTagDTO
import com.noctuai.standalone.service.model.tag.StreamSimpleViewDTO
import com.noctuai.standalone.service.model.tag.UpsertStreamTagDTO
import generated.com.noctuai.standalone.webapp.model.CreateStreamTagRequest
import generated.com.noctuai.standalone.webapp.model.StreamTagDetailedResponse
import generated.com.noctuai.standalone.webapp.model.StreamTagResponse
import generated.com.noctuai.standalone.webapp.model.TaggedStream
import generated.com.noctuai.standalone.webapp.model.UpdateStreamTagRequest

fun CreateStreamTagRequest.toModel() = UpsertStreamTagDTO(
    name = name,
    description = description
)

fun UpdateStreamTagRequest.toModel() = UpsertStreamTagDTO(
    name = name,
    description = description
)

fun PersistedStreamTagDTO.toResponseModel() = StreamTagResponse(
    id = id,
    name = name,
    description = description
)

fun DetailedStreamTagDTO.toResponseModel() = StreamTagDetailedResponse(
    id = id,
    name = name,
    description = description,
    taggedStreams = taggedStreams.map { it.toResponseModel() }
)

private fun StreamSimpleViewDTO.toResponseModel() = TaggedStream(
    streamId = id,
    streamName = name
)
