package com.noctuai.standalone.service.model.tag

import java.util.UUID

data class UpsertStreamTagDTO(val name: String, val description: String)

data class PersistedStreamTagDTO(val id: UUID, val name: String, val description: String)

data class StreamSimpleViewDTO(val id: String, val name: String)

data class DetailedStreamTagDTO(
    val id: UUID,
    val name: String,
    val description: String,
    val taggedStreams: List<StreamSimpleViewDTO>
)
