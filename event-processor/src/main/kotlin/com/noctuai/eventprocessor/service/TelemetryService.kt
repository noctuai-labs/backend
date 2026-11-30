package com.noctuai.eventprocessor.service

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.dto.telemetry.mapper.toTelemetryDTO
import com.noctuai.eventprocessor.config.DEFAULT_TELEMETRY_PROCESSING_DISPATCHER
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

@Service
class TelemetryService(
    private val telemetryProcessors: List<TelemetryProcessor>,
    private val availableAnalyticsService: AvailableAnalyticsService,
    private val streamVpaIdCache: StreamVpaIdCache,
    @Qualifier(DEFAULT_TELEMETRY_PROCESSING_DISPATCHER) private val telemetryDispatcher: CoroutineDispatcher
) {
    private val logger = KotlinLogging.logger { }
    private val telemetryDispatchingScope = createTelemetryDispatchingScope()
    private val streamProcessingLocks = ConcurrentHashMap<String, Mutex>()

    fun processTelemetry(payload: VPATelemetryDTO) {
        val vpaStreamId = payload.vpaStreamId
        logger.debug { "Received telemetry for vpaStreamId [ $vpaStreamId" }
        val streamId = streamVpaIdCache.getCorrespondingStreamId(vpaStreamId)
        val telemetryWithStreamId = payload.toTelemetryDTO(streamId)
        launchStreamTask(streamId) {
            logger.debug { "Processing telemetry for stream with id [ $streamId ] " }
            supervisorScope {
                getAvailableProcessorsForStream(telemetryWithStreamId.streamId).forEach {
                    val context = when (it.mainLoadType) {
                        ProcessingLoadType.CPU -> telemetryDispatcher
                        ProcessingLoadType.IO -> Dispatchers.IO
                    }
                    launch {
                        withContext(context) { it.processTelemetry(telemetryWithStreamId) }
                    }
                }
            }
        }
    }

    private fun getAvailableProcessorsForStream(streamId: String): List<TelemetryProcessor> {
        val activeAnalytics = availableAnalyticsService.getActiveAnalyticsForStream(streamId)
            .ifEmpty { return emptyList() }
        return telemetryProcessors.filter { (it.supportedAnalytics intersect activeAnalytics).isNotEmpty() }
    }

    private inline fun launchStreamTask(
        streamId: String,
        crossinline block: suspend CoroutineScope.() -> Unit
    ) = telemetryDispatchingScope.launch {
        streamProcessingLocks
            .getOrPut(streamId) { Mutex() }
            .withLock {
                logger.debug { "Locking telemetry processing for streamId: $streamId" }
                block()
                logger.debug { "Releasing telemetry processing lock for streamId: $streamId" }
            }
    }

    private fun createTelemetryDispatchingScope(): CoroutineScope {
        val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
            logger.error(throwable) { "Unhandled exception within TelemetryProcessingScope: $throwable" }
        }
        val coroutineName = CoroutineName("TelemetryProcessingScope")
        return CoroutineScope(dispatcher + exceptionHandler + coroutineName)
    }

    @PreDestroy
    private fun cleanUp() {
        telemetryDispatchingScope.cancel()
    }
}
