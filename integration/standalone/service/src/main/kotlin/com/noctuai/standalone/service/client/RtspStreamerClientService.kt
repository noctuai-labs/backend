package com.noctuai.standalone.service.client

import com.noctuai.commons.utils.runCatchingSuspend
import com.noctuai.standalone.service.config.RtspStreamerApi
import com.noctuai.standalone.service.exception.RtspStreamerClientException
import generated.com.noctuai.integrator.client.rtspStreamer.infrastructure.ClientException
import generated.com.noctuai.integrator.client.rtspStreamer.model.PathConf
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

@Service
class RtspStreamerClientService(
    private val rtspStreamerApi: RtspStreamerApi
) {
    private val logger = KotlinLogging.logger { }

    suspend fun addStream(vpaStreamId: String, streamUrl: String) = runHandlingBadRequest {
        logger.info { "Calling RTSP Streamer API for adding stream with VPA ID $vpaStreamId and url $streamUrl" }
        rtspStreamerApi.configPathsAdd(vpaStreamId, PathConf(source = streamUrl, sourceOnDemand = false))
    }

    suspend fun removeStream(vpaStreamId: String) = runHandlingBadRequest {
        logger.info { "Calling RTSP Streamer API for removing stream with VPA ID $vpaStreamId" }
        rtspStreamerApi.configPathsRemove(vpaStreamId)
    }

    suspend fun getAllVpaStreamsIds(): Set<String> = runHandlingBadRequest {
        logger.info { "Calling RTSP Streamer API for all stream VPA IDs retrieval" }
        rtspStreamerApi.pathsList().items.orEmpty().keys
    }

    private suspend inline fun <T : Any> runHandlingBadRequest(block: () -> T) =
        runCatchingSuspend(block)
            .onFailure {
                if (it is ClientException && it.statusCode == HttpStatus.BAD_REQUEST.value()) {
                    throw RtspStreamerClientException("RTSP StreamerClient exception: ${it.message}", it)
                }
            }.getOrThrow()
}
