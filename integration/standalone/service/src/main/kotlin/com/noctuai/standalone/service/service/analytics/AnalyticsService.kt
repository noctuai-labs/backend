package com.noctuai.standalone.service.service.analytics

import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.eventprocessor.service.AnalyticsMetadataStrategyHandler
import com.noctuai.eventprocessor.service.bedexit.BedExitEventSettingsCache
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.loadbalancer.exceptions.NoVPABoxAvailableException
import com.noctuai.loadbalancer.exceptions.VPABoxNotFoundException
import com.noctuai.loadbalancer.service.LoadbalancerService
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.extensions.toDTO
import com.noctuai.standalone.service.extensions.updateByDTO
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional
class AnalyticsService(
    private val streamRepository: StreamRepository,
    private val analyticsLicenseService: AnalyticsLicenseService,
    private val analyticsRepository: AnalyticsRepository,
    private val analyticsEventingSettingsService: AnalyticsEventingSettingsService,
    private val bedExitEventSettingsCache: BedExitEventSettingsCache,
    private val analyticsDetectionSettingsCacheService: AnalyticsDetectionSettingsCacheService,
    private val loadbalancerService: LoadbalancerService,
    private val analyticsMetadataStrategyHandler: AnalyticsMetadataStrategyHandler
) {
    private val logger = KotlinLogging.logger { }

    fun updateAnalytics(
        streamId: String,
        analyticsUpdateDTO: AnalyticsUpdateDTO
    ): AnalyticsDTO = runBlocking {
        checkIfStreamExists(streamId)
        val analytics = findAnalytics(streamId, analyticsUpdateDTO.type)
        val updated = analytics.updateByDTO(analyticsUpdateDTO).also { updateAnalyticsCache(it) }
        val savedAnalytics = analyticsRepository.save(updated)
        val vpaBoxId = savedAnalytics.stream.vpaBox?.id
            ?: throw VPABoxNotFoundException("VPA box not found for streamId: ${savedAnalytics.stream.id}")
        loadbalancerService.handleStateUpdate(vpaBoxId)
        savedAnalytics.toDTO()
    }

    fun getAnalytics(streamId: String, type: AnalyticsType): AnalyticsDTO {
        checkIfStreamExists(streamId)
        return findAnalytics(streamId, type).toDTO()
    }

    fun switchAnalyticsState(streamId: String, analyticsType: AnalyticsType, enabled: Boolean) = runBlocking {
        val stream = streamRepository.findByIdWithAnalytics(streamId) ?: throw StreamNotFoundException(streamId)
        val vpaBoxId = stream.vpaBox?.id
            ?: throw NoVPABoxAvailableException("No VPA Box available for stream with ID: $streamId")
        when (enabled) {
            true -> enableAnalyticsForStream(stream, analyticsType, vpaBoxId)
            false -> disableAnalyticsForStream(stream, analyticsType, vpaBoxId)
        }
        stream.getEnabledAnalyticsTypes()
    }

    private suspend fun enableAnalyticsForStream(
        stream: Stream,
        analyticsType: AnalyticsType,
        vpaBoxId: UUID
    ) {
        val oldAnalytics = stream.analytics.find { it.type == analyticsType }?.also { if (it.enabled) return }
        runHandlingSingleReservationRollback(streamId = stream.id, analyticsType = analyticsType) {
            if (oldAnalytics != null) {
                enableExistingAnalytics(oldAnalytics)
            } else {
                createNewAnalyticsForStream(stream = stream, analyticsType = analyticsType)
            }
            streamRepository.save(stream)
            loadbalancerService.handleStateUpdate(vpaBoxId)
        }
    }

    private suspend fun enableExistingAnalytics(analytics: Analytics) {
        analyticsLicenseService.reserveLicenseForAnalytics(analytics.stream.id, analytics.type)
        analytics.apply { enabled = true }
    }

    private suspend fun disableAnalyticsForStream(
        stream: Stream,
        analyticsType: AnalyticsType,
        vpaBoxId: UUID
    ) = stream.apply {
        val oldAnalytics = analytics.find { it.type == analyticsType }?.takeIf { it.enabled } ?: return@apply
        oldAnalytics.apply { enabled = false }
        streamRepository.save(stream)
        loadbalancerService.handleStateUpdate(vpaBoxId)
        analyticsLicenseService.removeLicenseReservationForAnalytics(stream.id, analyticsType)
    }

    suspend fun createNewAnalyticsForStream(
        stream: Stream,
        analyticsType: AnalyticsType
    ) {
        analyticsLicenseService.reserveLicenseForAnalytics(stream.id, analyticsType)
        analyticsEventingSettingsService.addInitialAnalyticsEventingSettings(stream.id, analyticsType)
        val analytics = Analytics.forType(type = analyticsType, stream = stream)
        stream.analytics += analytics
        updateAnalyticsCache(analytics)
    }

    suspend fun clearAllAnalyticsForStream(stream: Stream) {
        stream.analytics.forEach { analytics ->
            analytics.enabled = false
            analyticsEventingSettingsService.removeEventingSettings(analytics.stream.id, analytics.type)
            analyticsMetadataStrategyHandler.strategyFor(analytics.type).removeStreamAnalyticsMetadata(stream.id)
        }
        analyticsDetectionSettingsCacheService.removeAnalyticsDetectionSettingsCacheForStream(stream.id)
        analyticsLicenseService.clearReservationsForStream(stream.id)
    }

    private fun updateAnalyticsCache(analytics: Analytics) {
        val streamId = analytics.stream.id
        when (analytics) {
            is BedExitAnalytics -> bedExitEventSettingsCache.updateBedExitEventSettingsCache(streamId, analytics)
            else -> analyticsDetectionSettingsCacheService.updateCachedSettings(analytics, streamId)
        }
    }

    private fun checkIfStreamExists(streamId: String) {
        if (!streamRepository.existsById(streamId)) throw StreamNotFoundException(streamId)
    }

    private fun findAnalytics(streamId: String, type: AnalyticsType): Analytics =
        analyticsRepository.findByStreamIdAndType(streamId, type)
            ?: throw AnalyticsNotFoundException(streamId, type)

    suspend fun <T> runHandlingReservationsRollback(streamId: String, block: suspend () -> T) =
        runCatching {
            block()
        }.onFailure {
            logger.warn(it) { "Clearing license reservations for streamId: $streamId due to failure: ${it.message}" }
            analyticsLicenseService.clearReservationsForStream(streamId)
        }.getOrThrow()

    private suspend inline fun <T> runHandlingSingleReservationRollback(
        streamId: String,
        analyticsType: AnalyticsType,
        block: () -> T
    ) = runCatching {
        block()
    }.onFailure {
        logger.warn(it) { "Clearing $analyticsType license reservation for streamId: $streamId due to failure: ${it.message}" }
        analyticsLicenseService.removeLicenseReservationForAnalytics(streamId, analyticsType)
    }.getOrThrow()
}
