package com.noctuai.loadbalancer.service

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.loadbalancer.kafka.model.KafkaStreamStatus
import com.noctuai.loadbalancer.kafka.model.VpaStreamStatus
import com.noctuai.loadbalancer.mapper.toStatusInEntity
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.util.UUID

internal class StreamStatusServiceTest {
    private val streamVpaIdCache: StreamVpaIdCache = mockk()
    private val streamStatusCache: StreamStatusCache = mockk(relaxed = true)

    private val tested = StreamStatusService(
        streamVpaIdCache = streamVpaIdCache,
        streamStatusCache = streamStatusCache
    )

    @ParameterizedTest
    @EnumSource(VpaStreamStatus::class)
    fun `should process VPA status updating cache`(status: VpaStreamStatus) {
        // Given
        val (streamId, vpaStreamId) = getStreamIdAndVpaStreamIdMockingCache()
        val vpaBoxId = UUID.randomUUID()
        val kafkaStreamStatus = KafkaStreamStatus(appId = vpaBoxId, vpaStreamId = vpaStreamId, status = status)

        // When
        tested.processStatusMessage(kafkaStreamStatus)

        // Then
        verify { streamStatusCache.updateStatus(streamId, status.toStatusInEntity()) }
    }

    private fun getStreamIdAndVpaStreamIdMockingCache(): Pair<String, String> {
        val streamId = UUID.randomUUID().toString()
        val vpaStreamId = UUID.randomUUID().toString()
        every { streamVpaIdCache.getCorrespondingVpaStreamId(streamId) } returns vpaStreamId
        every { streamVpaIdCache.getCorrespondingStreamId(vpaStreamId) } returns streamId
        return streamId to vpaStreamId
    }
}
