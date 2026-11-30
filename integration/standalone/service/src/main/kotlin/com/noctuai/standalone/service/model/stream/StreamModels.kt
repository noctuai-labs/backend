package com.noctuai.standalone.service.model.stream

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.StreamStatus
import com.noctuai.standalone.service.model.tag.PersistedStreamTagDTO
import java.util.UUID

data class StreamDTO(
    val id: String,
    val vpaStreamId: String,
    val name: String,
    val url: String,
    val username: String?,
    val passwordExists: Boolean,
    val enabledAnalytics: List<AnalyticsType>,
    val assignedTags: List<PersistedStreamTagDTO>,
    val status: StreamStatus
)

data class UpdateStreamDTO(
    val id: String,
    val name: String,
    val url: String,
    val username: String? = null,
    val password: String? = null,
    val newTagsIds: List<UUID>,
    val removedTagsIds: List<UUID>
)

data class NewStreamDTO(
    val name: String,
    val url: String,
    val username: String? = null,
    val password: String? = null,
    val selectedAnalytics: Set<AnalyticsType>,
    val assignedTagsIds: List<UUID>
)
