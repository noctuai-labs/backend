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
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assertions.assertIterableEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID

internal class VPABoxServiceTest {
    private val vpaBoxRepository: VPABoxRepository = mockk()
    private val loadbalancerService: LoadbalancerService = mockk()
    private val vpaBoxKafkaClient: VPABoxKafkaClient = mockk()

    private val tested = VPABoxService(vpaBoxRepository, loadbalancerService, vpaBoxKafkaClient)

    @BeforeEach
    fun setUp() {
        every { vpaBoxRepository.save(any()) } returnsArgument 0
        justRun { vpaBoxRepository.deleteById(any()) }
        justRun { vpaBoxKafkaClient.sendPoisonPill(any(), any()) }
        justRun { loadbalancerService.rebalanceUnassignedStreams() }
    }

    @Test
    fun `should register new box with initializing state`() {
        // Given
        val vpaBoxId = UUID.randomUUID()
        val capability = 5
        val availableAnalytics = listOf(AnalyticsType.FallDetection, AnalyticsType.FireSmoke)
        val computeType = VPABoxComputeType.gpu
        val status = VPABoxStatus.INITIALIZING
        every { vpaBoxRepository.existsById(vpaBoxId) } returns false

        // When
        val result = tested.registerVPABox(vpaBoxId, capability, availableAnalytics, computeType, status)

        // Then
        Assertions.assertEquals(vpaBoxId, result.id)
        Assertions.assertEquals(capability, result.capability)
        Assertions.assertEquals(availableAnalytics, result.availableAnalytics)
        verify(exactly = 0) { loadbalancerService.rebalanceUnassignedStreams() }
    }

    @Test
    fun `should throw VPABoxAlreadyExistsException when registering already existing box`() {
        // Given
        val vpaBoxId = UUID.randomUUID()
        val capability = 5
        val availableAnalytics = listOf(AnalyticsType.FallDetection, AnalyticsType.FireSmoke)
        val computeType = VPABoxComputeType.gpu
        val status = VPABoxStatus.INITIALIZING
        every { vpaBoxRepository.existsById(vpaBoxId) } returns true

        // When Then
        Assertions.assertThrows(VPABoxAlreadyExistsException::class.java) {
            tested.registerVPABox(vpaBoxId, capability, availableAnalytics, computeType, status)
        }
    }

    @Test
    fun `should remove VPA box and send poison pill message and call rebalanceUnassignedJobs`() {
        // Given
        val vpaBoxId = UUID.randomUUID()
        val poisonPillReason = "test poison pill reason"
        every { vpaBoxRepository.existsById(vpaBoxId) } returns true
        val expectedPoisonPill = KafkaPoisonPill(vpaBoxId, poisonPillReason)

        // When
        tested.removeVPABox(vpaBoxId, poisonPillReason)

        // Then
        verify(exactly = 1) { vpaBoxRepository.deleteById(vpaBoxId) }
        verify(exactly = 1) { vpaBoxKafkaClient.sendPoisonPill(any(), expectedPoisonPill) }
        verify(exactly = 1) { loadbalancerService.rebalanceUnassignedStreams() }
    }

    @Test
    fun `should send poison pill and then throw VPABoxNotFoundException when registering already existing box`() {
        // Given
        val vpaBoxId = UUID.randomUUID()
        every { vpaBoxRepository.existsById(vpaBoxId) } returns false

        // When Then
        assertThrows<VPABoxNotFoundException> {
            tested.removeVPABox(vpaBoxId, "test reason")
        }
    }

    @Test
    fun `should return all existing VPA boxes`() {
        // Given
        val boxesIds = List(3) { UUID.randomUUID() }
        every { vpaBoxRepository.existsById(match { it in boxesIds }) } returns true
        every { vpaBoxRepository.findAll() } returns boxesIds.map { id ->
            mockk<VPABox>(relaxed = true).also { box -> every { box.id } returns id }
        }

        // When
        val result = tested.getAll()

        // Then
        assertIterableEquals(boxesIds, result.map { it.id })
    }
}
