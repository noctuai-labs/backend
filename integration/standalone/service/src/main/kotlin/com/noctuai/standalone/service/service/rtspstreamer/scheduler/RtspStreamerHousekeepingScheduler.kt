package com.noctuai.standalone.service.service.rtspstreamer.scheduler

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.utils.runCatchingSuspend
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.service.rtspstreamer.RtspStreamerService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class RtspStreamerHousekeepingScheduler(
    private val streamRepository: StreamRepository,
    private val rtspStreamerService: RtspStreamerService,
    private val streamVpaIdCache: StreamVpaIdCache
) {
    private val logger = KotlinLogging.logger { }

    @Scheduled(cron = "\${application.rtsp-streamer.house-keeping.scheduler.cron}")
    fun synchronizeRtspStreamerWithDB() = runBlocking {
        val streamsInDB =
            streamRepository.findAll().associateBy { streamVpaIdCache.getCorrespondingVpaStreamId(it.id) }
        val streamIdsInRtspStreamer = rtspStreamerService.getAllRegisteredVpaStreamsIds()

        val streamsIdsToBeRegistered = streamsInDB.keys - streamIdsInRtspStreamer
        val streamIdsToBeDeregistered = streamIdsInRtspStreamer - streamsInDB.keys

        logger.info {
            """RTSP Streamer Housekeeping: Triggering RTSP Stream jobs:
                    registration for stream IDs: $streamsIdsToBeRegistered,
                    deregistration for stream IDs: $streamIdsToBeDeregistered
            """.trimMargin()
        }
        streamsIdsToBeRegistered.forEach {
            launch { triggerStreamRegistration(streamsInDB.getValue(it)) }
        }

        streamIdsToBeDeregistered.forEach { streamId ->
            launch { triggerStreamDeregistration(streamId) }
        }
    }

    private suspend fun triggerStreamRegistration(stream: Stream) =
        runCatchingSuspend {
            rtspStreamerService.addStream(stream, verifyRtspStream = false)
        }.onSuccess {
            logger.info { "Successfully triggered RTSP Stream registration for stream with ID ${stream.id}" }
        }.onFailure {
            logger.warn(it) { "Failed triggering RTSP Stream registration for stream with ID ${stream.id}" }
        }

    private suspend fun triggerStreamDeregistration(streamId: String) =
        runCatchingSuspend {
            rtspStreamerService.removeStream(streamId)
        }.onSuccess {
            logger.info { "Successfully triggered RTSP Stream deregistration for stream with ID $streamId" }
        }.onFailure {
            logger.warn(it) { "Failed triggering RTSP Stream deregistration for stream with ID $streamId" }
        }
}
