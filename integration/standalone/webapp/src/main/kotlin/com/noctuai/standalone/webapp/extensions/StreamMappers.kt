package com.noctuai.standalone.webapp.extensions

import com.noctuai.standalone.service.model.stream.NewStreamDTO
import com.noctuai.standalone.service.model.stream.StreamDTO
import com.noctuai.standalone.service.model.stream.UpdateStreamDTO
import generated.com.noctuai.standalone.webapp.model.NewStreamRequest
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamRequest

fun StreamDTO.toResponseModel() = StreamResponse(
    id = id,
    vpaStreamId = vpaStreamId,
    name = name,
    url = url,
    username = username,
    passwordExists = passwordExists,
    status = status.toResponseModel(),
    enabledAnalytics = enabledAnalytics.map { it.toApiModel() },
    assignedTags = assignedTags.map { it.toResponseModel() }
)

fun NewStreamRequest.toModel() = NewStreamDTO(
    name = name,
    url = url,
    username = username,
    password = password,
    selectedAnalytics = selectedAnalytics.map { it.toModel() }.toSet(),
    assignedTagsIds = assignedTagsIds
)

fun UpdateStreamRequest.toModel(streamId: String) = UpdateStreamDTO(
    id = streamId,
    name = name,
    url = url,
    username = username,
    password = password,
    newTagsIds = newTagsIds,
    removedTagsIds = removedTagsIds
)
