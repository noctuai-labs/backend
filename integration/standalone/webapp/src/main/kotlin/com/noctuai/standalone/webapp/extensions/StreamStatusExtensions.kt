package com.noctuai.standalone.webapp.extensions

import com.noctuai.commons.enums.StreamStatus
import generated.com.noctuai.standalone.webapp.model.StreamStatus as StreamStatusInApi

fun StreamStatus.toResponseModel() = when (this) {
    StreamStatus.CONNECTING -> StreamStatusInApi.CONNECTING
    StreamStatus.CONNECTED -> StreamStatusInApi.CONNECTED
    StreamStatus.REMOVED -> StreamStatusInApi.DISCONNECTED
    StreamStatus.NOT_ASSIGNED -> StreamStatusInApi.CONNECTING
}
