package com.noctuai.integrationtest.analytics

import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.TEST_STREAM_NAME
import com.noctuai.commons.utils.collection.TEST_STREAM_URL
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.createExpectedKafkaAnalyticControlRequest
import com.noctuai.integrationtest.collection.toBasicVpaStreamData
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.LicenseSkippingSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.sources.StreamAnalyticsUpdateIntegrationTestSources
import com.noctuai.integrationtest.sources.StreamAnalyticsUpdateIntegrationTestSources.AnalyticsIntegrationTestInput
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.assertMatchingAnalyticControls
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Import
import kotlin.time.Duration.Companion.seconds

@Import(SimpleStreamCreationSetup::class)
class StreamAnalyticsUpdateIT(
    consumerFactory: TestKafkaConsumerFactory,
    private val licenseSkippingSetup: LicenseSkippingSetup,
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    @Value("\${application.rtsp-streamer.api.rtsp-url}") private val restreamerUrl: String,
    kafkaProducerTopics: KafkaProducerTopics,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    private val kafkaConsumer =
        consumerFactory.createVPAConsumer<AnalyticControlRequest>(kafkaProducerTopics.vpaAnalyticControlRequest)

    @ParameterizedTest
    @MethodSource("generateAnalyticsIntegrationTestInput")
    fun `should successfully create stream with analytics and then update this analytics`(
        input: AnalyticsIntegrationTestInput
    ) {
        // Given
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(input.analyticsType)
        licenseSkippingSetup.mockAvailableAnalytics(input.analyticsType)
        val streamName = TEST_STREAM_NAME
        val streamUrl = TEST_STREAM_URL

        // When
        val createdStream = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = streamName,
            streamUrl = streamUrl,
            selectedAnalytics = listOf(input.analyticsType)
        )

        val basicVpaStreamData = createdStream.toBasicVpaStreamData(restreamerUrl)
        val expectedKafkaMessageOnStreamCreation = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBox.id,
            expectedSettings = input.expectedAnalyticsSettingsOnStreamCreation,
            analyticsType = input.analyticsType
        )
        val analyticsUpdateResponse = RestCalls.updateAnalytics(
            analyticsUpdateDTO = input.analyticsUpdateRequestDTO,
            streamId = createdStream.id,
            typeToExtract = input.expectedAnalyticsResponse::class
        )
        val expectedKafkaMessageOnAnalyticsUpdate = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBox.id,
            expectedSettings = input.expectedAnalyticsSettingsOnAnalyticsUpdate,
            analyticsType = input.analyticsType
        )

        // Then
        assertThat(analyticsUpdateResponse).isEqualTo(input.expectedAnalyticsResponse)
        assertCorrectAnalyticControlRequestsForCreationAndUpdate(
            expectedAnalyticControlRequestOnCreation = expectedKafkaMessageOnStreamCreation,
            expectedAnalyticControlRequestOnUpdate = expectedKafkaMessageOnAnalyticsUpdate,
            vpaStreamId = createdStream.vpaStreamId
        )
    }

    private fun assertCorrectAnalyticControlRequestsForCreationAndUpdate(
        expectedAnalyticControlRequestOnCreation: AnalyticControlRequest,
        expectedAnalyticControlRequestOnUpdate: AnalyticControlRequest,
        vpaStreamId: String
    ) {
        await.atMost(2.seconds).untilCompleted {
            val actualAnalyticControlRequests = kafkaConsumer.getUpdatedRecords(1.seconds)
            val messagesForStream =
                actualAnalyticControlRequests.filter { it.streams.keys == setOf(vpaStreamId) }
            assertThat(messagesForStream).hasSize(2)

            val (messageOnCreation, messageOnUpdate) = messagesForStream
            assertMatchingAnalyticControls(messageOnCreation, expectedAnalyticControlRequestOnCreation)
            assertMatchingAnalyticControls(messageOnUpdate, expectedAnalyticControlRequestOnUpdate)
        }
    }

    private fun generateAnalyticsIntegrationTestInput() = StreamAnalyticsUpdateIntegrationTestSources.sources()
}
