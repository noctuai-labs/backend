package com.noctuai.loadbalancer.service

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.loadbalancer.exceptions.NoVPABoxAvailableException
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.VPABoxRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional
class LoadbalancerService(
    private val streamRepository: StreamRepository,
    private val vpaBoxRepository: VPABoxRepository,
    private val analyticControlService: AnalyticControlService,
    private val streamStatusCache: StreamStatusCache
) {
    private val logger = KotlinLogging.logger { }

    fun rebalanceUnassignedStreams() = runBlocking {
        logger.info { "Rebalancing not assigned streams" }
        val streamsToRebalance = streamRepository.findAllMissingVpaBoxWithAnalytics()
        streamsToRebalance.onEach { stream ->
            try {
                val newBox = getMostSuitableBox(stream)
                stream.apply { vpaBox = newBox }
            } catch (e: NoVPABoxAvailableException) {
                logger.warn { "No box available - stream [ ${stream.id} ] not assigned!" }
                streamStatusCache.updateInitialStatus(stream.id)
            }
        }
        streamRepository.saveAll(streamsToRebalance)
        val affectedVPABoxesIds = streamsToRebalance.mapNotNull { it.vpaBox?.id }.toSet()
        affectedVPABoxesIds.forEach {
            launch { handleStateUpdate(it) }
        }
    }

    suspend fun assignNewStream(stream: Stream) {
        logger.info { "Assigning stream [ ${stream.id} ] to best VPA box and notifying VPA" }
        val vpaBox = getMostSuitableBox(stream)
        stream.apply { this.vpaBox = vpaBox }
        streamRepository.save(stream)
        analyticControlService.handleAnalyticControlRequest(vpaBox.id)
    }

    suspend fun removeStream(stream: Stream) {
        logger.info { "Proceeding with VPA stream removal for streamId: ${stream.id}" }
        val vpaBoxId = stream.vpaBox?.id ?: run {
            logger.info { "Stream with ID ${stream.id} has no VPA box assigned, skipping unassigning stream from VPA" }
            return
        }
        stream.apply { vpaBox = null }
        streamRepository.save(stream)
        analyticControlService.handleAnalyticControlRequest(vpaBoxId)
    }

    suspend fun handleStateUpdate(vpaBoxId: UUID) {
        logger.info { "Handling state update of assigned streams and analytics for vpaBoxId: $vpaBoxId" }
        analyticControlService.handleAnalyticControlRequest(vpaBoxId)
    }

    private fun getMostSuitableBox(stream: Stream): VPABox {
        val requiredAnalytics = stream.getEnabledAnalyticsTypes()
        return vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY)
            .filter { it.currentStreams.size < it.capability && it.availableAnalytics.containsAll(requiredAnalytics) }
            .minByOrNull { it.currentStreams.size }
            ?: throw NoVPABoxAvailableException()
    }
}
