package com.noctuai.loadbalancer.service

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.collection.TEST_STREAM_URL
import com.noctuai.loadbalancer.exceptions.NoVPABoxAvailableException
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.VPABoxRepository
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.api.assertThrows
import java.util.UUID

@TestInstance(Lifecycle.PER_CLASS)
internal class LoadbalancerServiceTest {
    private val streamRepository: StreamRepository = mockk()
    private val vpaBoxRepository: VPABoxRepository = mockk()
    private val analyticControlService: AnalyticControlService = mockk()
    private val streamStatusCache: StreamStatusCache = mockk()

    private val tested = LoadbalancerService(
        streamRepository = streamRepository,
        vpaBoxRepository = vpaBoxRepository,
        analyticControlService = analyticControlService,
        streamStatusCache = streamStatusCache
    )

    @BeforeEach
    fun setUp() {
        every { streamRepository.save(any()) } returnsArgument 0
        every { streamRepository.findAll() } returns emptyList()
        every { streamRepository.saveAll(any<List<Stream>>()) } returnsArgument 0
        coJustRun { analyticControlService.handleAnalyticControlRequest(any()) }
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should assign stream to vpa box and invoke analytic control handling when assigning new stream`() = runTest {
        // Given
        val stream = createStream(AnalyticsType.PPE)
        val freeBox = createVPABox()
        every { vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY) } returns listOf(freeBox)

        // When
        tested.assignNewStream(stream)

        // Then
        coVerify {
            streamRepository.save(match { it.vpaBox == freeBox })
            analyticControlService.handleAnalyticControlRequest(freeBox.id)
        }
    }

    @Test
    fun `should choose VPA box with fewest number of assigned streams when assigning new stream`() = runTest {
        // Given
        val stream = createStream(AnalyticsType.PPE)
        val vpaBoxWithAssignedStream = createVPABox().apply {
            currentStreams.add(createStream(AnalyticsType.PPE))
        }
        val vpaBoxWithNoAssignedStreams = createVPABox()
        every {
            vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY)
        } returns listOf(vpaBoxWithAssignedStream, vpaBoxWithNoAssignedStreams)

        // When
        tested.assignNewStream(stream)

        // Then
        verify {
            streamRepository.save(match { it.id == stream.id && it.vpaBox == vpaBoxWithNoAssignedStreams })
        }
        coVerify {
            analyticControlService.handleAnalyticControlRequest(vpaBoxWithNoAssignedStreams.id)
        }
    }

    @Test
    fun `should throw NoVPABoxAvailableException if no VPA boxes are available for analytics`() = runTest {
        // Given
        val stream = createStream(AnalyticsType.PPE)
        val vpaBox = createVPABox(listOf(AnalyticsType.FallDetection))
        every { vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY) } returns listOf(vpaBox)

        // Expect
        assertThrows<NoVPABoxAvailableException> {
            tested.assignNewStream(stream)
        }
    }

    @Test
    fun `should throw NoVPABoxAvailableException when there are no VPA boxes`() = runTest {
        // Given
        val stream = createStream(AnalyticsType.PPE)
        every { vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY) } returns emptyList()

        // When Then
        assertThrows<NoVPABoxAvailableException> {
            tested.assignNewStream(stream)
        }
    }

    @Test
    fun `should rebalance unassigned jobs`() {
        // Given
        val stream1 = createStream(AnalyticsType.PPE, AnalyticsType.FallDetection)
        val stream2 = createStream(AnalyticsType.PPE)
        val vpaBox = createVPABox()
        every { streamRepository.findAllMissingVpaBoxWithAnalytics() } returns listOf(stream1, stream2)
        every { vpaBoxRepository.findByStatusFetchingStreams(VPABoxStatus.READY) } returns listOf(vpaBox)

        // When
        tested.rebalanceUnassignedStreams()

        // Then
        verify {
            streamRepository.saveAll(
                match<Iterable<Stream>> { streams ->
                    val streamsSet = streams.toSet()
                    streamsSet.size == 2 &&
                        streamsSet.any { it.id == stream1.id && it.vpaBox?.id == vpaBox.id } &&
                        streamsSet.any { it.id == stream2.id && it.vpaBox?.id == vpaBox.id }
                }
            )
        }

        coVerify(exactly = 1) {
            analyticControlService.handleAnalyticControlRequest(vpaBox.id)
        }
    }

    @Test
    fun `should invoke analytic control handling when requested`() = runTest {
        // Given
        val vpaBoxId = UUID.randomUUID()

        // When
        tested.handleStateUpdate(vpaBoxId)

        // Then
        coVerify(exactly = 1) {
            analyticControlService.handleAnalyticControlRequest(vpaBoxId)
        }
    }

    @Test
    fun `should properly invoke analytic control logic when deleting stream with vpa box assigned`() = runTest {
        // Given
        val vpaBox = createVPABox(AnalyticsType.entries)
        val stream = createStream(vpaBox.availableAnalytics).apply { this.vpaBox = vpaBox }

        // When
        tested.removeStream(stream)

        // Then
        coVerify {
            analyticControlService.handleAnalyticControlRequest(vpaBox.id)
        }
        verify {
            streamRepository.save(match { it.id == stream.id && it.vpaBox == null })
        }
    }

    @Test
    fun `should skip logic responsible for unassigning stream from VPA when stream has no VPA box on deletion`() =
        runTest {
            // Given
            val stream = createStream(AnalyticsType.entries)

            // When
            tested.removeStream(stream)

            // Then
            verify {
                analyticControlService wasNot called
                streamRepository wasNot called
            }
        }

    private fun createStream(vararg enabledAnalytics: AnalyticsType) =
        Stream(url = TEST_STREAM_URL, name = TEST_STREAM_NAME).apply {
            enabledAnalytics.forEach { analyticsType ->
                analytics.add(Analytics.forType(analyticsType, this).apply { enabled = true })
            }
        }

    private fun createStream(enabledAnalytics: Collection<AnalyticsType>) =
        createStream(*enabledAnalytics.toTypedArray())

    private fun createVPABox(
        availableAnalytics: List<AnalyticsType> = AnalyticsType.entries
    ) = VPABox(
        id = UUID.randomUUID(),
        availableAnalytics = availableAnalytics,
        capability = 5,
        status = VPABoxStatus.READY
    )
}
