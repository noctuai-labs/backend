package com.noctuai.standalone.service.service.license

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.loadbalancer.service.LoadbalancerService
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Component
class LicenseValidationFailureHandler(
    private val streamRepository: StreamRepository,
    private val analyticsLicenseService: AnalyticsLicenseService,
    private val loadbalancerService: LoadbalancerService,
    private val streamStatusCache: StreamStatusCache
) {
    private val logger = KotlinLogging.logger { }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun handleFailure() = runBlocking {
        logger.info { "Disabling all analytics and removing assigned VPA tasks" }
        val allStreams = streamRepository.findAllWithAnalytics()
        val affectedVpaBoxesIds = allStreams.mapNotNull { it.vpaBox?.id }.toSet()
        allStreams.onEach { stream ->
            stream.vpaBox = null
            streamStatusCache.updateInitialStatus(stream.id)
            stream.analytics.forEach { analytics -> analytics.enabled = false }
        }.run(streamRepository::saveAllAndFlush)
        allStreams.forEach { analyticsLicenseService.clearReservationsForStream(it.id) }

        supervisorScope {
            affectedVpaBoxesIds.forEach {
                launch { loadbalancerService.handleStateUpdate(it) }
            }
        }
    }
}
