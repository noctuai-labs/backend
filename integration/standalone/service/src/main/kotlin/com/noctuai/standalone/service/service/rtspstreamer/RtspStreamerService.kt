package com.noctuai.standalone.service.service.rtspstreamer

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.persistence.model.Stream
import com.noctuai.standalone.service.client.RtspStreamerClientService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.springframework.stereotype.Service
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val RTSP_PROTOCOL_PREFIX = "rtsp://"

@Service
class RtspStreamerService(
    private val rtspStreamerClientService: RtspStreamerClientService,
    private val rtspStreamVerificationService: RTSPStreamVerificationService,
    private val streamVpaIdCache: StreamVpaIdCache
) {
    private val logger = KotlinLogging.logger { }

    suspend fun addStream(stream: Stream, verifyRtspStream: Boolean = true) {
        val streamUrl = stream.getCompleteStreamUrl()
        if (verifyRtspStream) {
            withContext(Dispatchers.IO) {
                rtspStreamVerificationService.verifyRTSPStream(streamUrl)
            }
        }
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(stream.id)
        logger.info {
            "Adding RTSP stream with url: ${stream.url} with id: ${stream.id} and VPA Stream Id: $vpaStreamId"
        }
        rtspStreamerClientService.addStream(vpaStreamId, streamUrl)
    }

    suspend fun removeStream(streamId: String) {
        val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(streamId)
        logger.info { "Removing rtsp stream with VPA Stream ID: $vpaStreamId" }
        rtspStreamerClientService.removeStream(vpaStreamId)
    }

    suspend fun getAllRegisteredVpaStreamsIds(): Set<String> {
        logger.info { "Querying Restreamer for all streams" }
        return rtspStreamerClientService.getAllVpaStreamsIds()
    }

    private fun Stream.getCompleteStreamUrl() =
        if (username != null && password != null) buildStreamUrlWithCredentials() else url

    private fun Stream.buildStreamUrlWithCredentials(): String {
        val encodedPassword = URLEncoder.encode(password, StandardCharsets.UTF_8)
        val encodedUsername = URLEncoder.encode(username, StandardCharsets.UTF_8)
        val formattedLoginAndPassword = "$encodedUsername:$encodedPassword@"
        return url.replace(RTSP_PROTOCOL_PREFIX, "$RTSP_PROTOCOL_PREFIX$formattedLoginAndPassword")
    }
}
