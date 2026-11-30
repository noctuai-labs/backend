package com.noctuai.standalone.service.service.stream

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.commons.enums.StreamStatus
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.persistence.repository.StreamRepository
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class StreamStatusCacheImpl(
    streamRepository: StreamRepository
) : StreamStatusCache {

    private val statusesMap = ConcurrentHashMap<String, StreamStatus>()

    init {
        streamRepository.findAllStreamIds().forEach { updateInitialStatus(it) }
    }

    override fun getStatus(streamId: String) =
        statusesMap[streamId] ?: throw StreamNotFoundException("Stream status not found for stream with ID: $streamId")

    override fun updateStatus(streamId: String, newStatus: StreamStatus) {
        statusesMap.compute(streamId) { _, oldStatus ->
            when {
                oldStatus == null && newStatus == StreamStatus.REMOVED -> null
                else -> newStatus
            }
        }
    }

    override fun updateInitialStatus(streamId: String) {
        updateStatus(streamId, StreamStatus.NOT_ASSIGNED)
    }

    override fun removeStatus(streamId: String) {
        statusesMap.remove(streamId)
    }
}
