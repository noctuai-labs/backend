package com.noctuai.standalone.service.extensions

import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.StreamTag
import com.noctuai.standalone.service.model.tag.DetailedStreamTagDTO
import com.noctuai.standalone.service.model.tag.PersistedStreamTagDTO
import com.noctuai.standalone.service.model.tag.StreamSimpleViewDTO
import com.noctuai.standalone.service.model.tag.UpsertStreamTagDTO

fun UpsertStreamTagDTO.toEntity() = StreamTag(
    name = name,
    description = description
)

fun StreamTag.toModel() = PersistedStreamTagDTO(
    id = id,
    name = name,
    description = description
)

fun StreamTag.toDetailedModel() = DetailedStreamTagDTO(
    id = id,
    name = name,
    description = description,
    taggedStreams = streams.map { it.toSimpleView() }
)

private fun Stream.toSimpleView() = StreamSimpleViewDTO(
    id = id,
    name = name
)

fun StreamTag.updateWith(updatedTag: UpsertStreamTagDTO) = apply {
    name = updatedTag.name
    description = updatedTag.description
}
