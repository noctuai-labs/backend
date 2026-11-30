package com.noctuai.standalone.service.extensions

import com.noctuai.commons.enums.StreamStatus
import com.noctuai.persistence.model.Stream
import com.noctuai.standalone.service.model.stream.NewStreamDTO
import com.noctuai.standalone.service.model.stream.StreamDTO
import com.noctuai.standalone.service.model.stream.UpdateStreamDTO

fun NewStreamDTO.toEntity() = Stream(
    name = name,
    url = url,
    username = username,
    password = password
)

fun Stream.updateWith(updateStreamDTO: UpdateStreamDTO): StreamUpdateResult {
    val oldPassword = password
    val oldUsername = username
    val oldUrl = url

    apply {
        name = updateStreamDTO.name
        password = updateStreamDTO.getNewPassword(password)
        username = updateStreamDTO.username
        url = updateStreamDTO.url
    }

    val credentialsChanged = url != oldUrl || username != oldUsername || password != oldPassword
    return StreamUpdateResult(credentialsChanged = credentialsChanged)
}

@JvmInline
value class StreamUpdateResult(val credentialsChanged: Boolean)

fun Stream.toModel(vpaStreamId: String, streamStatus: StreamStatus) = StreamDTO(
    id = id,
    vpaStreamId = vpaStreamId,
    name = name,
    url = url,
    username = username,
    passwordExists = !this.password.isNullOrEmpty(),
    status = streamStatus,
    enabledAnalytics = getEnabledAnalyticsTypes(),
    assignedTags = tags.map { it.toModel() }
)

private fun UpdateStreamDTO.getNewPassword(oldPassword: String?) = when (password) {
    "" -> null
    null -> oldPassword
    else -> password
}
