package com.noctuai.integrationtest.mocks

import com.noctuai.integrationtest.util.post
import com.noctuai.integrationtest.util.respond
import com.noctuai.integrationtest.util.toRequest
import com.noctuai.integrationtest.util.verifyRequest
import com.noctuai.integrationtest.util.withStatus
import org.springframework.http.HttpStatus

private const val RTSP_STREAMER_ADD_STREAM_PATH = "/v1/config/paths/add"
private const val RTSP_STREAMER_REMOVE_STREAM_PATH = "/v1/config/paths/remove"

object StreamerServerMocks {
    const val RTSP_STREAMER_SUB_PATH = "/rtsp"

    fun mockStreamerAddNewStreamRequest(vpaStreamId: String? = null) {
        val streamSubPath = vpaStreamId ?: ".*"
        toRequest {
            post("$RTSP_STREAMER_SUB_PATH$RTSP_STREAMER_ADD_STREAM_PATH/$streamSubPath")
        } respond {
            withStatus(HttpStatus.OK)
        }
    }

    fun mockStreamerRemoveStreamRequest(vpaStreamId: String? = null) {
        val streamSubPath = vpaStreamId ?: ".*"
        toRequest {
            post("$RTSP_STREAMER_SUB_PATH$RTSP_STREAMER_REMOVE_STREAM_PATH/$streamSubPath")
        } respond {
            withStatus(HttpStatus.OK)
        }
    }

    fun verifyStreamerAddNewStreamRequest(vpaStreamId: String, count: Int = 1) {
        verifyRequest(count = count) {
            post("$RTSP_STREAMER_SUB_PATH$RTSP_STREAMER_ADD_STREAM_PATH/$vpaStreamId")
        }
    }

    fun verifyStreamerRemoveStreamRequest(vpaStreamId: String, count: Int = 1) {
        verifyRequest(count = count) {
            post("$RTSP_STREAMER_SUB_PATH$RTSP_STREAMER_REMOVE_STREAM_PATH/$vpaStreamId")
        }
    }
}
