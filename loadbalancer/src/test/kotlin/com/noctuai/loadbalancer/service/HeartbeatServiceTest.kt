package com.noctuai.loadbalancer.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxComputeType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.loadbalancer.config.HeartbeatConfig
import com.noctuai.loadbalancer.kafka.model.KafkaVPABoxStart
import com.noctuai.persistence.model.VPABox
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.UUID

private const val POISON_PILL_MESSAGE_BACKEND_INITIALIZATION = "Backend initialization"
private const val POISON_PILL_MESSAGE_NO_HEARTBEAT = "VPA box did not send heartbeat in %d ms"

internal class HeartbeatServiceTest {
    private val vpaBoxService: VPABoxService = mockk()
    private val heartbeatConfig = HeartbeatConfig(200L)

    private fun initiateTestedService() = HeartbeatService(
        vpaBoxService = vpaBoxService,
        heartbeatConfig = heartbeatConfig
    )

    @BeforeEach
    fun setUp() {
        every { vpaBoxService.getAll() } returns emptyList()
        justRun { vpaBoxService.removeVPABox(any(), any()) }
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should remove all existing VPA Boxes on init`() {
        // Given
        val vpaBoxesIds = List(10) { UUID.randomUUID() }
        val vpaBoxes = vpaBoxesIds.map { givenId ->
            mockk<VPABox>(relaxed = true) { every { id } returns givenId }
        }
        every { vpaBoxService.getAll() } returns vpaBoxes

        // When (create new instance)
        initiateTestedService()

        // Then
        vpaBoxesIds.forEach { id ->
            verify {
                vpaBoxService.removeVPABox(vpaBoxId = id, reason = POISON_PILL_MESSAGE_BACKEND_INITIALIZATION)
            }
        }
    }

    @Test
    fun `should create new VPA Box when state is initializing`() {
        // Given
        val tested = initiateTestedService()
        val message = KafkaVPABoxStart(
            appId = UUID.randomUUID(),
            maxStreams = 5,
            analytics = listOf(AnalyticsType.FireSmoke),
            compute = VPABoxComputeType.gpu,
            state = VPABoxStatus.INITIALIZING
        )
        every { vpaBoxService.registerVPABox(message.appId, any(), any(), any(), any()) } returns mockk(relaxed = true)

        // When
        tested.processStartMessage(message)

        // Then
        verify(exactly = 1) {
            vpaBoxService.registerVPABox(
                vpaBoxId = message.appId,
                capability = any(),
                availableAnalytics = any(),
                computeType = message.compute,
                status = message.state
            )
        }
        Assertions.assertNotNull(tested.heartbeatTimers[message.appId])
    }

    @Test
    fun `should update VPA Box when state is ready and box is registered`() {
        // Given
        val tested = initiateTestedService()
        val appId = UUID.randomUUID()
        val initializingMessage = KafkaVPABoxStart(
            appId = appId,
            maxStreams = 5,
            analytics = listOf(AnalyticsType.FireSmoke),
            compute = VPABoxComputeType.gpu,
            state = VPABoxStatus.INITIALIZING
        )
        every { vpaBoxService.registerVPABox(appId, any(), any(), any(), any()) } returns mockk(relaxed = true)
        justRun { vpaBoxService.startVPABox(appId) }
        tested.processStartMessage(initializingMessage)
        verify(exactly = 0) { vpaBoxService.startVPABox(appId) }
        Assertions.assertNotNull(tested.heartbeatTimers[appId])
        val readyMessage = KafkaVPABoxStart(
            appId = appId,
            maxStreams = 5,
            analytics = listOf(AnalyticsType.FireSmoke),
            compute = VPABoxComputeType.gpu,
            state = VPABoxStatus.READY
        )

        // When
        tested.processStartMessage(readyMessage)

        // Then
        verify(exactly = 1) { vpaBoxService.startVPABox(appId) }
    }

    @Test
    fun `should delete VPA Box if it is not sending health message`() {
        // Given
        val tested = initiateTestedService()
        val message = KafkaVPABoxStart(
            appId = UUID.randomUUID(),
            maxStreams = 5,
            analytics = listOf(AnalyticsType.FireSmoke),
            compute = VPABoxComputeType.gpu,
            state = VPABoxStatus.INITIALIZING
        )
        every { vpaBoxService.registerVPABox(message.appId, any(), any(), any(), any()) } returns mockk(relaxed = true)

        tested.processStartMessage(message)
        tested.processHeartbeatMessage(message.appId)
        verify(exactly = 0) { vpaBoxService.removeVPABox(message.appId, any()) }

        // When
        // Nothing happens
        Thread.sleep(heartbeatConfig.maxPingTimeoutMs + 100)

        // Then
        verify(exactly = 1) {
            vpaBoxService.removeVPABox(
                vpaBoxId = message.appId,
                reason = POISON_PILL_MESSAGE_NO_HEARTBEAT.format(heartbeatConfig.maxPingTimeoutMs)
            )
        }
        assertNull(tested.heartbeatTimers[message.appId])
    }

    @Test
    fun `should react to health message from VPA Box`() {
        // Given
        val tested = initiateTestedService()
        val message = KafkaVPABoxStart(
            appId = UUID.randomUUID(),
            maxStreams = 5,
            analytics = listOf(AnalyticsType.FireSmoke),
            compute = VPABoxComputeType.gpu,
            state = VPABoxStatus.INITIALIZING
        )
        every { vpaBoxService.registerVPABox(message.appId, any(), any(), any(), any()) } returns mockk(relaxed = true)
        tested.processStartMessage(message)

        // When
        val notTooLong = heartbeatConfig.maxPingTimeoutMs / 2
        Thread.sleep(notTooLong)
        tested.processHeartbeatMessage(message.appId)
        verify(exactly = 0) { vpaBoxService.removeVPABox(message.appId, any()) }
        Thread.sleep(heartbeatConfig.maxPingTimeoutMs / 2)

        // Then
        verify(exactly = 0) { vpaBoxService.removeVPABox(message.appId, any()) }
        Assertions.assertNotNull(tested.heartbeatTimers[message.appId])
    }
}
