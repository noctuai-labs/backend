package com.noctuai.standalone.service.service.rtspstreamer.scheduler

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.service.rtspstreamer.RtspStreamerService
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import java.util.UUID

class RtspStreamerHousekeepingLogicTest {
    private val streamRepository = mockk<StreamRepository>()
    private val rtspStreamerService = mockk<RtspStreamerService>()
    private val streamVpaIdCache = mockk<StreamVpaIdCache>()
    private val rtspStreamerHousekeepingScheduler = RtspStreamerHousekeepingScheduler(
        streamRepository = streamRepository,
        rtspStreamerService = rtspStreamerService,
        streamVpaIdCache = streamVpaIdCache
    )

    @Test
    fun `should properly trigger RTSP Streamer service for synchronizing RTSP streams`() {
        // Given
        val mockedStreamsInDB = List(20) { UUID.randomUUID().toString() }
            .associateWith { streamId ->
                mockk<Stream> { every { id } returns streamId }
            }

        val missingStreamIdsToBeRegistered = mockedStreamsInDB.keys.shuffled().take(8).toSet()
        val additionalStreamIdsToBeDeregistered = List(7) { UUID.randomUUID().toString() }.toSet()
        val mockedRtspStreamIds =
            mockedStreamsInDB.keys - missingStreamIdsToBeRegistered + additionalStreamIdsToBeDeregistered
        every { streamVpaIdCache.getCorrespondingVpaStreamId(any()) } returnsArgument 0
        every { streamRepository.findAll() } returns mockedStreamsInDB.values.toList()
        coEvery { rtspStreamerService.getAllRegisteredVpaStreamsIds() } returns mockedRtspStreamIds
        coJustRun { rtspStreamerService.addStream(any(), any()) }
        coJustRun { rtspStreamerService.removeStream(any()) }

        // When
        rtspStreamerHousekeepingScheduler.synchronizeRtspStreamerWithDB()

        // Then
        coVerify(exactly = missingStreamIdsToBeRegistered.size) { rtspStreamerService.addStream(any(), any()) }
        missingStreamIdsToBeRegistered.forEach { streamId ->
            coVerify { rtspStreamerService.addStream(mockedStreamsInDB[streamId]!!, false) }
        }

        coVerify(exactly = additionalStreamIdsToBeDeregistered.size) { rtspStreamerService.removeStream(any()) }
        additionalStreamIdsToBeDeregistered.forEach { streamId ->
            coVerify { rtspStreamerService.removeStream(streamId) }
        }
    }
}
