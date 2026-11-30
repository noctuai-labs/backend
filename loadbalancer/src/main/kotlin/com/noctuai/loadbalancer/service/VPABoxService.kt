package com.noctuai.loadbalancer.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxComputeType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.loadbalancer.exceptions.VPABoxAlreadyExistsException
import com.noctuai.loadbalancer.exceptions.VPABoxNotFoundException
import com.noctuai.loadbalancer.kafka.client.VPABoxKafkaClient
import com.noctuai.loadbalancer.kafka.model.KafkaPoisonPill
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.repository.VPABoxRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional
class VPABoxService(
    private val vpaBoxRepository: VPABoxRepository,
    private val loadbalancerService: LoadbalancerService,
    private val vpaBoxKafkaClient: VPABoxKafkaClient
) {

    fun registerVPABox(
        vpaBoxId: UUID,
        capability: Int,
        availableAnalytics: List<AnalyticsType>,
        computeType: VPABoxComputeType,
        status: VPABoxStatus
    ): VPABox {
        if (vpaBoxRepository.existsById(vpaBoxId)) {
            throw VPABoxAlreadyExistsException()
        }
        val newVPABox = VPABox(
            id = vpaBoxId,
            capability = capability,
            availableAnalytics = availableAnalytics,
            computeType = computeType,
            status = status
        )
        return vpaBoxRepository.save(newVPABox)
    }

    fun startVPABox(vpaBoxId: UUID) {
        val vpaBox = vpaBoxRepository.findById(vpaBoxId).orElseThrow { VPABoxNotFoundException() }
        vpaBox.status = VPABoxStatus.READY
        vpaBoxRepository.save(vpaBox)
        loadbalancerService.rebalanceUnassignedStreams()
    }

    fun removeVPABox(vpaBoxId: UUID, reason: String) {
        vpaBoxKafkaClient.sendPoisonPill(vpaBoxId, KafkaPoisonPill(vpaBoxId, reason))
        if (!vpaBoxRepository.existsById(vpaBoxId)) {
            throw VPABoxNotFoundException()
        }
        vpaBoxRepository.deleteById(vpaBoxId)
        loadbalancerService.rebalanceUnassignedStreams()
    }

    fun getAll(): List<VPABox> = vpaBoxRepository.findAll()
}
