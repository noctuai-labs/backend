package com.noctuai.standalone.service.service.rtspstreamer

import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.pollDelay
import com.noctuai.commons.utils.pollInterval
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.exception.InvalidRTSPStreamException
import com.noctuai.standalone.service.exception.NonRetryableException
import io.mockk.Runs
import io.mockk.andThenJust
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.apache.commons.lang3.RandomStringUtils
import org.awaitility.kotlin.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@TestInstance(Lifecycle.PER_CLASS)
class RtspStreamRestorationServiceTest {
    private val streamRepository = mockk<StreamRepository>()
    private val rtspStreamerService = mockk<RtspStreamerService>()

    private fun initiateTestedService() {
        RtspStreamRestorationService(
            streamRepository = streamRepository,
            rtspStreamerService = rtspStreamerService
        )
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should properly trigger RTSP Streamer API for all streams`() {
        // Given
        val mockedStreams = getMockedStreams(10)
        every { streamRepository.findAll() } returns mockedStreams

        mockedStreams.forEach {
            val streamId = it.id
            every { streamRepository.existsById(streamId) } returns true
            coJustRun { rtspStreamerService.addStream(it) }
        }

        // When
        initiateTestedService()

        // Then
        await.atMost(5.seconds).untilAsserted {
            mockedStreams.forEach { stream ->
                coVerify(exactly = 1) { rtspStreamerService.addStream(stream) }
            }
        }
    }

    @Test
    fun `should retry until success triggering RTSP Streamer API for streams`() {
        // Given
        val mockedStreams = getMockedStreams(10)
        every { streamRepository.findAll() } returns mockedStreams

        val retriesNeededPerStream = mockedStreams.associateWith { Random.nextInt(0, 10) }
        retriesNeededPerStream.forEach { (stream, numberOfRetries) ->
            val streamId = stream.id
            every { streamRepository.existsById(streamId) } returns true
            mockStreamTriggeringSuccess(stream = stream, numberOfRetriesNeeded = numberOfRetries)
        }

        // When
        initiateTestedService()

        // Then
        await.atMost(5.seconds).pollInterval(200.milliseconds).untilAsserted {
            retriesNeededPerStream.forEach { (stream, expectedNumberOfRetries) ->
                coVerify(exactly = expectedNumberOfRetries + 1) { rtspStreamerService.addStream(stream) }
            }
        }
    }

    @Test
    fun `should not retry triggering RTSP Streamer API when failure cause is NonRetryableException`() {
        // Given
        val mockedStreams = getMockedStreams(10)
        every { streamRepository.findAll() } returns mockedStreams

        val retryableFailuresPerStream = mockedStreams.associateWith { Random.nextInt(0, 10) }
        val nonRetryableFailuresPerStream = 10
        retryableFailuresPerStream.forEach { (stream, numberOfRetryableFailures) ->
            val streamId = stream.id
            every { streamRepository.existsById(streamId) } returns true
            mockStreamTriggeringNonRetryableFailure(
                stream = stream,
                normalFailures = numberOfRetryableFailures,
                nonRetryableFailures = nonRetryableFailuresPerStream
            )
        }

        // When
        initiateTestedService()

        // Then
        await.pollDelay(2.seconds).atMost(5.seconds).pollInterval(200.milliseconds).untilAsserted {
            retryableFailuresPerStream.forEach { (stream, expectedNumberOfRetries) ->
                coVerify(exactly = expectedNumberOfRetries + 1) { rtspStreamerService.addStream(stream) }
            }
        }
    }

    @Test
    fun `should stop retrying triggering RTSP Streamer when stream no longer exists in DB`() {
        // Given
        val mockedStreams = getMockedStreams(10)
        every { streamRepository.findAll() } returns mockedStreams
        val fixedRetriesPerStream = 10
        val retriesAfterStreamNoLongerExistInDB = mockedStreams.associateWith {
            Random.nextInt(0, 5)
        }

        mockedStreams.forEach { stream ->
            val streamId = stream.id
            mockStreamTriggeringSuccess(stream = stream, numberOfRetriesNeeded = fixedRetriesPerStream)

            val timesStreamExistsInDB = retriesAfterStreamNoLongerExistInDB[stream]!!
            every {
                streamRepository.existsById(streamId)
            } returnsMany List(timesStreamExistsInDB) { true } + false
        }

        // When
        initiateTestedService()

        // Then
        await.atMost(5.seconds).pollInterval(200.milliseconds).untilAsserted {
            mockedStreams.forEach { stream ->
                coVerify(exactly = 1 + retriesAfterStreamNoLongerExistInDB[stream]!!) {
                    rtspStreamerService.addStream(stream)
                }
            }
        }
    }

    private fun mockStreamTriggeringSuccess(stream: Stream, numberOfRetriesNeeded: Int) {
        when (numberOfRetriesNeeded) {
            0 -> coJustRun { rtspStreamerService.addStream(stream) }
            else -> coEvery {
                rtspStreamerService.addStream(stream)
            } throwsMany List(numberOfRetriesNeeded) {
                InvalidRTSPStreamException(stream.url)
            } andThenJust Runs
        }
    }

    private fun mockStreamTriggeringNonRetryableFailure(
        stream: Stream,
        normalFailures: Int,
        nonRetryableFailures: Int
    ) {
        coEvery {
            rtspStreamerService.addStream(stream)
        } throwsMany List(normalFailures) {
            InvalidRTSPStreamException(stream.url)
        } andThenThrowsMany List(nonRetryableFailures) {
            object : NonRetryableException("Sample NonRetryableException") {}
        }
    }

    private fun getMockedStreams(numberOfStreams: Int) = List(numberOfStreams) {
        mockk<Stream> {
            every { id } returns "stream_id_$it"
            every { url } returns "rtsp://best-stream-ever-$it.com/stream/$it"
            every { username } returns RandomStringUtils.randomAlphanumeric(10)
            every { password } returns RandomStringUtils.random(20)
        }
    }
}
