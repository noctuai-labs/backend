package com.noctuai.eventprocessor.service

import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.runCatchingSuspend
import com.noctuai.eventprocessor.config.ReportEventModeConfig
import com.noctuai.eventprocessor.extensions.containsAnalytics
import com.noctuai.eventprocessor.extensions.toEntity
import com.noctuai.persistence.model.analytics.Telemetry
import com.noctuai.persistence.repository.TelemetryRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.milliseconds

@Service
class PersistingTelemetryProcessor(
    private val telemetryRepository: TelemetryRepository,
    reportEventModeConfig: ReportEventModeConfig
) : TelemetryProcessor {
    private val logger = KotlinLogging.logger { }
    override val mainLoadType = ProcessingLoadType.IO

    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(
        AnalyticsType.FireSmoke,
        AnalyticsType.FireSmokeTunnel,
        AnalyticsType.PPE,
        AnalyticsType.FlareInspection
    )
    private val batchSaveInterval = reportEventModeConfig.persistence.batchSaveIntervalMillis.milliseconds

    private val streamTelemetries = ConcurrentHashMap<String, StreamProcessedTelemetries>()
    private val persistingScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val schedulerScope = CoroutineScope(Executors.newSingleThreadExecutor().asCoroutineDispatcher())

    init {
        schedulerScope.launch { runPeriodicBatchSaves() }
    }

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        if (supportedAnalytics.any { telemetryPayload.containsAnalytics(it) }) {
            streamTelemetries
                .getOrPut(telemetryPayload.streamId) { StreamProcessedTelemetries() }
                .run { persistenceSynchronizationMutex.withLock { telemetries += telemetryPayload.toEntity() } }
        }
    }

    private suspend fun runPeriodicBatchSaves() {
        while (coroutineContext.isActive) {
            delay(batchSaveInterval)
            runCatchingSuspend {
                saveTelemetryBatchAndClearCache()
            }.onFailure {
                logger.error(it) { "Failed persisting reporting telemetries within scheduled job, exception:" }
            }
        }
    }

    private suspend fun saveTelemetryBatchAndClearCache() {
        logger.debug { "Persisting telemetries within periodic job" }
        val telemetriesToStore = streamTelemetries.values.flatMap {
            it.persistenceSynchronizationMutex.withLock {
                val oldTelemetries = it.telemetries.toList()
                it.telemetries.clear()
                oldTelemetries
            }
        }
        persistingScope.launch {
            telemetryRepository.saveAll(telemetriesToStore)
            logger.debug { "Successfully persisted ${telemetriesToStore.size} telemetries" }
        }
    }

    private data class StreamProcessedTelemetries(
        val persistenceSynchronizationMutex: Mutex = Mutex(),
        val telemetries: MutableList<Telemetry> = mutableListOf()
    )

    @PreDestroy
    private fun cleanUp() {
        persistingScope.cancel()
        schedulerScope.cancel()
    }
}
