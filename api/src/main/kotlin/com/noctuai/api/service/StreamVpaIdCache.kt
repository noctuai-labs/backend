package com.noctuai.api.service

interface StreamVpaIdCache {

    fun updateVpaStreamIdMapping(streamId: String): String

    fun getCorrespondingStreamId(vpaStreamId: String): String

    fun getCorrespondingVpaStreamId(streamId: String): String

    fun removeStreamVpaIdMapping(streamId: String)
}
