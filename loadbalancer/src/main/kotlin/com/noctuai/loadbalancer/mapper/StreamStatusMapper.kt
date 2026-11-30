package com.noctuai.loadbalancer.mapper

import com.noctuai.commons.enums.StreamStatus
import com.noctuai.loadbalancer.kafka.model.VpaStreamStatus

fun VpaStreamStatus.toStatusInEntity() = when (this) {
    VpaStreamStatus.CONNECTING -> StreamStatus.CONNECTING
    VpaStreamStatus.CONNECTED -> StreamStatus.CONNECTED
    VpaStreamStatus.REMOVED -> StreamStatus.REMOVED
}
