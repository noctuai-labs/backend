package com.noctuai.standalone.service.service.stream

import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.persistence.repository.StreamRepository
import org.springframework.stereotype.Service

@Service
class StreamSimpleDataService(
    private val streamRepository: StreamRepository
) {
    fun getStreamName(streamId: String) =
        streamRepository.findStreamNameById(streamId) ?: throw StreamNotFoundException(streamId)
}
