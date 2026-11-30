package com.noctuai.standalone.service.service.stream

import com.google.common.collect.BiMap
import com.google.common.collect.HashBiMap
import com.google.common.collect.Maps
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.persistence.repository.StreamRepository
import org.springframework.stereotype.Component
import java.util.UUID

typealias StreamId = String
typealias VpaStreamId = String

@Component
class StreamVpaIdCacheImpl(
    streamRepository: StreamRepository
) : StreamVpaIdCache {

    private val streamIdToVpaStreamIdMappingCache: BiMap<StreamId, VpaStreamId> =
        Maps.synchronizedBiMap(HashBiMap.create())

    init {
        streamRepository.findAllStreamIds().forEach { updateVpaStreamIdMapping(it) }
    }

    override fun updateVpaStreamIdMapping(streamId: String): String {
        val newVpaStreamId = UUID.randomUUID().toString()
        streamIdToVpaStreamIdMappingCache[streamId] = newVpaStreamId
        return newVpaStreamId
    }

    override fun getCorrespondingVpaStreamId(streamId: String): String =
        streamIdToVpaStreamIdMappingCache[streamId] ?: throw StreamNotFoundException(streamId)

    override fun getCorrespondingStreamId(vpaStreamId: String): String =
        streamIdToVpaStreamIdMappingCache.inverse()[vpaStreamId] ?: throw StreamNotFoundException(
            vpaStreamId,
            "Stream not found for vpaStreamId: $vpaStreamId"
        )

    override fun removeStreamVpaIdMapping(streamId: String) {
        streamIdToVpaStreamIdMappingCache.remove(streamId)
    }
}
