package com.noctuai.standalone.service.service.rtspstreamer

import com.noctuai.commons.utils.runCatchingSuspend
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.exception.NonRetryableException
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.springframework.stereotype.Service
import kotlin.concurrent.thread

@Service
class RtspStreamRestorationService(
    private val streamRepository: StreamRepository,
    private val rtspStreamerService: RtspStreamerService
) {
    private val logger = KotlinLogging.logger { }

    init {
        thread(isDaemon = true, name = "rtsp-stream-restoration-thread") {
            triggerRtspStreamRestoration()
        }
    }

    private fun triggerRtspStreamRestoration(): Unit = runBlocking {
        val allStreams = streamRepository.findAll().ifEmpty { return@runBlocking }
        logger.info { "Triggering RTSP Streamer recovery for streams with IDs: ${allStreams.map { it.id }}" }

        var streamsLeftToRecover = allStreams.recoverAndFilterStreamsNeedingRetry(isFirstTry = true)

        while (streamsLeftToRecover.isNotEmpty()) {
            streamsLeftToRecover = streamsLeftToRecover.recoverAndFilterStreamsNeedingRetry(isFirstTry = false)
        }
    }

    private suspend fun List<Stream>.recoverAndFilterStreamsNeedingRetry(isFirstTry: Boolean) = coroutineScope {
        this@recoverAndFilterStreamsNeedingRetry
            .map { async { it to restoreStreamIfNeeded(it, isFirstTry = isFirstTry) } }
            .awaitAll()
            .mapNotNull { (stream, restorationResult) ->
                stream.takeIf { restorationResult == RestorationResult.FAILED_RETRYABLE }
            }
    }

    private suspend fun restoreStreamIfNeeded(stream: Stream, isFirstTry: Boolean): RestorationResult {
        val streamExistsInDB = isFirstTry || withContext(Dispatchers.IO) {
            streamRepository.existsById(stream.id)
        }

        return when (streamExistsInDB) {
            false -> RestorationResult.NOT_NEEDED
            else -> runCatchingSuspend { rtspStreamerService.addStream(stream) }
                .fold(
                    onSuccess = {
                        logger.info { "Successfully triggered RTSP streamer for stream with ID ${stream.id}" }
                        RestorationResult.SUCCEEDED
                    },
                    onFailure = {
                        logger.warn(it) { "Failed triggering RTSP streamer for stream with ID ${stream.id}" }
                        if (it is NonRetryableException) {
                            logger.warn { "Skipping further RTSP Streamer recovery of stream with ID ${stream.id} due to NonRetryableException" }
                            RestorationResult.FAILED_NON_RETRYABLE
                        } else {
                            RestorationResult.FAILED_RETRYABLE
                        }
                    }
                )
        }
    }

    private enum class RestorationResult {
        SUCCEEDED,
        FAILED_RETRYABLE,
        FAILED_NON_RETRYABLE,
        NOT_NEEDED
    }
}
