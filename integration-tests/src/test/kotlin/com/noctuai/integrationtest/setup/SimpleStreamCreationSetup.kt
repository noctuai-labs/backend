package com.noctuai.integrationtest.setup

import com.ninjasquad.springmockk.MockkBean
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.integrationtest.mocks.StreamerServerMocks
import com.noctuai.integrationtest.starter.MockServerStarter
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.repository.VPABoxRepository
import com.noctuai.standalone.service.service.rtspstreamer.RTSPStreamVerificationService
import com.noctuai.standalone.webapp.extensions.toApiModel
import generated.com.noctuai.standalone.webapp.model.NewStreamRequest
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamRequest
import io.mockk.clearMocks
import io.mockk.coJustRun
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID

@TestConfiguration
@Import(AnalyticControlResponseMockingSetup::class)
class SimpleStreamCreationSetup(
    private val vpaBoxRepository: VPABoxRepository,
    private val analyticControlResponseMockingSetup: AnalyticControlResponseMockingSetup,
    @MockkBean private val rtspStreamVerificationService: RTSPStreamVerificationService
) : TestSetup {

    override fun afterEach() {
        clearMocks(rtspStreamVerificationService)
    }

    override fun beforeEach() {
        analyticControlResponseMockingSetup.mockAnalyticControlResponse()
    }

    fun setupStreamMocksAndCreateStreamOnRestCall(newStreamRequest: NewStreamRequest): StreamResponse {
        StreamerServerMocks.mockStreamerAddNewStreamRequest()
        coJustRun { rtspStreamVerificationService.verifyRTSPStream(newStreamRequest.url) }
        return RestCalls.createStream(newStreamRequest)
    }

    fun setupStreamMocksAndCreateStreamOnRestCall(
        selectedAnalytics: Iterable<AnalyticsType>,
        streamName: String = RandomStringUtils.randomAlphanumeric(10),
        streamUrl: String = RandomStringUtils.randomAlphanumeric(10),
        assignedTagsIds: Iterable<UUID> = emptyList()
    ): StreamResponse = setupStreamMocksAndCreateStreamOnRestCall(
        NewStreamRequest(
            name = streamName,
            url = streamUrl,
            selectedAnalytics = selectedAnalytics.map { it.toApiModel() },
            assignedTagsIds = assignedTagsIds.toList()
        )
    )

    fun setupStreamMocksAndUpdateStreamOnRestCall(
        updateStreamRequest: UpdateStreamRequest,
        streamId: String
    ): StreamResponse {
        StreamerServerMocks.mockStreamerAddNewStreamRequest()
        StreamerServerMocks.mockStreamerRemoveStreamRequest()
        coJustRun { rtspStreamVerificationService.verifyRTSPStream(updateStreamRequest.url) }
        return RestCalls.updateStream(streamId, updateStreamRequest)
    }

    fun prepareVpaBox(analyticsTypes: Iterable<AnalyticsType>): VPABox = VPABox(
        id = UUID.randomUUID(),
        capability = 100,
        availableAnalytics = analyticsTypes.toList(),
        status = VPABoxStatus.READY
    ).run(vpaBoxRepository::save)

    fun prepareVpaBox(analyticsType: AnalyticsType): VPABox = prepareVpaBox(listOf(analyticsType))
}

interface WithRTSPStreamerMockServerProperties {
    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun rtspStreamerProperties(registry: DynamicPropertyRegistry) {
            registry.add("application.rtsp-streamer.api.api-url") {
                "${MockServerStarter.url}${StreamerServerMocks.RTSP_STREAMER_SUB_PATH}"
            }
        }
    }
}
