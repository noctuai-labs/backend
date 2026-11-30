package com.noctuai.standalone.service.service.rtspstreamer

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.standalone.service.client.RtspStreamerClientService
import com.noctuai.standalone.service.utils.TEST_RTSP_STREAM_PASSWORD
import com.noctuai.standalone.service.utils.TEST_RTSP_STREAM_URL
import com.noctuai.standalone.service.utils.TEST_RTSP_STREAM_USERNAME
import com.noctuai.standalone.service.utils.TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS
import com.noctuai.standalone.service.utils.TEST_STREAM_NAME
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class RtspStreamerServiceTest {
    private val rtspStreamerClientService: RtspStreamerClientService = mockk()
    private val rtspStreamVerificationService: RTSPStreamVerificationService = mockk()
    private val streamVpaIdCache: StreamVpaIdCache = mockk()
    private val tested = RtspStreamerService(
        rtspStreamerClientService = rtspStreamerClientService,
        rtspStreamVerificationService = rtspStreamVerificationService,
        streamVpaIdCache = streamVpaIdCache
    )

    @Test
    fun `should add RTSP stream`() = runTest {
        // Given
        val stream = prepareSampleRTSPStreamEntity()
        val vpaStreamId = UUID.randomUUID().toString()
        every { streamVpaIdCache.getCorrespondingVpaStreamId(stream.id) } returns vpaStreamId
        coJustRun { rtspStreamVerificationService.verifyRTSPStream(TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS) }
        coJustRun {
            rtspStreamerClientService.addStream(
                vpaStreamId,
                TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS
            )
        }

        // When
        tested.addStream(stream)

        // Then
        coVerify { rtspStreamVerificationService.verifyRTSPStream(TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS) }
        coVerify { rtspStreamerClientService.addStream(vpaStreamId, TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS) }
    }

    @Test
    fun `should remove RTSP stream`() = runTest {
        // Given
        val stream = prepareSampleRTSPStreamEntity()
        val vpaStreamId = UUID.randomUUID().toString()
        every { streamVpaIdCache.getCorrespondingVpaStreamId(stream.id) } returns vpaStreamId
        coJustRun { rtspStreamerClientService.removeStream(vpaStreamId) }

        // When
        tested.removeStream(stream.id)

        // Then
        coVerify { rtspStreamerClientService.removeStream(vpaStreamId) }
    }

    private fun prepareSampleRTSPStreamEntity(
        streamName: String = TEST_STREAM_NAME,
        testUserName: String = TEST_RTSP_STREAM_USERNAME,
        testPassword: String = TEST_RTSP_STREAM_PASSWORD
    ) = Stream(
        url = TEST_RTSP_STREAM_URL,
        name = streamName,
        username = testUserName,
        password = testPassword
    ).apply { this.analytics.add(Analytics.forType(AnalyticsType.FireSmoke, this)) }
}
