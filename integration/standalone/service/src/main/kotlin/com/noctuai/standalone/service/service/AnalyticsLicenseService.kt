package com.noctuai.standalone.service.service

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.compute
import com.noctuai.commons.utils.flatMap
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.standalone.service.exception.AnalyticsLicenseLimitExceeded
import com.noctuai.standalone.service.exception.AnalyticsLicenseNotFound
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class AnalyticsLicenseService(
    private val analyticsRepository: AnalyticsRepository
) : AvailableAnalyticsService {
    private val logger = KotlinLogging.logger { }
    private var numberOfAllowedLicensesPerAnalytics = mapOf<AnalyticsType, Int>()

    private val analyticsTypeLocks = ConcurrentHashMap<AnalyticsType, Mutex>()
    private val currentActiveStreams = ConcurrentHashMap<AnalyticsType, Set<String>>()

    fun assignAnalyticsLicenses(licenseDTO: LicenseDTO) {
        numberOfAllowedLicensesPerAnalytics = licenseDTO.toAnalyticLicensesMap()
        reserveLicensesForExistingStreams()
    }

    suspend fun clearReservationsForStream(streamId: String) {
        currentActiveStreams
            .filterValues { streamId in it }
            .keys
            .forEach { removeLicenseReservationForAnalytics(streamId, it) }
    }

    override fun getRegisteredAnalyticsTypes() = numberOfAllowedLicensesPerAnalytics.keys

    override fun getRemainingAvailableAnalytics(): Map<AnalyticsType, Int> =
        numberOfAllowedLicensesPerAnalytics.mapValues { (analyticsType, initialCount) ->
            initialCount - (currentActiveStreams[analyticsType]?.size ?: 0)
        }

    override fun getActiveAnalyticsForStream(streamId: String) = currentActiveStreams
        .filterValues { streamId in it }
        .keys

    fun getActiveStreamsForAnalytics(analyticsType: AnalyticsType) = currentActiveStreams[analyticsType].orEmpty()

    suspend fun reserveLicenseForAnalytics(streamId: String, analyticsType: AnalyticsType): Set<String> =
        runExclusiveLicenseReservationTask(analyticsType, LicenseReservationTask.RESERVATION) {
            val allowedAnalyticsCount =
                numberOfAllowedLicensesPerAnalytics[analyticsType] ?: throw AnalyticsLicenseNotFound(analyticsType)

            currentActiveStreams.compute(analyticsType) { oldStreams ->
                (oldStreams.orEmpty() + streamId).also { newStreams ->
                    if (newStreams.size > allowedAnalyticsCount) throw AnalyticsLicenseLimitExceeded(analyticsType)
                }
            }
        }

    suspend fun removeLicenseReservationForAnalytics(streamId: String, analyticsType: AnalyticsType): Set<String> =
        runExclusiveLicenseReservationTask(analyticsType, LicenseReservationTask.REMOVAL) {
            currentActiveStreams.computeIfPresent(analyticsType) { _, oldStreams ->
                oldStreams - streamId
            }.orEmpty()
        }

    private fun reserveLicensesForExistingStreams(): Unit = runBlocking {
        val (analyticsToRestore, analyticsToDisable) = analyticsRepository.findAllByEnabledTrue()
            .groupBy { it.type }
            .entries.partition { (type, analyticsList) ->
                analyticsList.size <= numberOfAllowedLicensesPerAnalytics.getOrDefault(type, 0)
            }.flatMap { it.value }

        analyticsToRestore.forEach { reserveLicenseForAnalytics(it.stream.id, it.type) }

        analyticsToDisable
            .takeIf { it.isNotEmpty() }
            ?.onEach { it.enabled = false }
            ?.run(analyticsRepository::saveAll)
    }

    private suspend inline fun <T> runExclusiveLicenseReservationTask(
        analyticsType: AnalyticsType,
        task: LicenseReservationTask,
        block: () -> T
    ): T {
        val traceId = UUID.randomUUID().toString()
        return analyticsTypeLocks.getOrPut(analyticsType) {
            Mutex()
        }.withLock {
            logger.info { "Running license reservation task $task for analyticsType: $analyticsType, traceId: $traceId" }
            runCatching { block() }
                .onSuccess { logger.info { "License reservation task with traceID $traceId succeeded" } }
                .onFailure { logger.warn { "License reservation task with traceID $traceId failed with reason: $it" } }
                .getOrThrow()
        }
    }

    private enum class LicenseReservationTask { RESERVATION, REMOVAL }
}
