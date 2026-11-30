package com.noctuai.api.service

import com.noctuai.commons.enums.StreamStatus

interface StreamStatusCache {
    fun getStatus(streamId: String): StreamStatus

    fun updateStatus(streamId: String, newStatus: StreamStatus)

    fun updateInitialStatus(streamId: String)

    fun removeStatus(streamId: String)
}
