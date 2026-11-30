package com.noctuai.integrationtest.stream

import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.LicenseSkippingSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.kafka.TestVpaKafkaTemplate
import com.noctuai.loadbalancer.kafka.model.KafkaStreamStatus
import com.noctuai.loadbalancer.kafka.model.VpaStreamStatus
import com.noctuai.loadbalancer.mapper.toStatusInEntity
import com.noctuai.standalone.webapp.extensions.toResponseModel
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import kotlin.time.Duration.Companion.seconds
import generated.com.noctuai.standalone.webapp.model.StreamStatus as StreamStatusInApi

@Import(SimpleStreamCreationSetup::class, LicenseSkippingSetup::class)
class StreamStatusIT(
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val kafkaTemplate: TestVpaKafkaTemplate,
    private val licenseSkippingSetup: LicenseSkippingSetup,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    @Test
    fun `should return CONNECTING status for newly created stream`() {
        // Given
        val selectedAnalytics = SUPPORTED_ANALYTICS_TYPES
        licenseSkippingSetup.mockAvailableAnalytics(selectedAnalytics)
        simpleStreamCreationSetup.prepareVpaBox(selectedAnalytics)

        // When
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = RandomStringUtils.randomAlphabetic(10),
            streamUrl = RandomStringUtils.randomAlphanumeric(20),
            selectedAnalytics = selectedAnalytics
        )

        // Then
        assertThat(streamResponse.status).isEqualTo(StreamStatusInApi.CONNECTING)
    }

    @Test
    fun `should properly update stream status on kafka message and retrieve it while getting stream`() {
        // Given
        val selectedAnalytics = SUPPORTED_ANALYTICS_TYPES
        licenseSkippingSetup.mockAvailableAnalytics(selectedAnalytics)
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(selectedAnalytics)
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = RandomStringUtils.randomAlphabetic(10),
            streamUrl = RandomStringUtils.randomAlphanumeric(20),
            selectedAnalytics = selectedAnalytics
        )
        val newVpaStreamStatus = (VpaStreamStatus.entries - VpaStreamStatus.CONNECTING).random()
        val expectedStatusOnGet = newVpaStreamStatus.toStatusInEntity().toResponseModel()
        val streamStatusEvent = KafkaStreamStatus(
            appId = vpaBox.id,
            vpaStreamId = streamResponse.vpaStreamId,
            status = newVpaStreamStatus
        )

        // When
        kafkaTemplate.sendStreamStatusEvent(streamStatusEvent)

        // Then
        await.atMost(5.seconds).untilCompleted {
            val getStreamResponse = RestCalls.getStream(streamResponse.id)
            assertThat(getStreamResponse.status).isEqualTo(expectedStatusOnGet)
        }
    }
}
