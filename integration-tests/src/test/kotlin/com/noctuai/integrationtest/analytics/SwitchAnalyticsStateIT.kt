package com.noctuai.integrationtest.analytics

import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.compute
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.BasicVpaStreamData
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.createDefaultAnalyticsSettings
import com.noctuai.integrationtest.collection.createExpectedKafkaAnalyticControlRequest
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.collection.toBasicVpaStreamData
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.assertMatchingAnalyticControls
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.loadbalancer.mapper.toAnalyticsSettingsDTO
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = SUPPORTED_ANALYTICS_TYPES.map { it.toAnalyticsLicenseDTO(count = Random.nextInt(5..10)) }
)
private val analyticsLicensesMap = licenseDTO.toAnalyticLicensesMap()

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class SwitchAnalyticsStateIT(
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val analyticsRepository: AnalyticsRepository,
    @Value("\${application.rtsp-streamer.api.rtsp-url}") private val restreamerUrl: String,
    kafkaProducerTopics: KafkaProducerTopics,
    consumerFactory: TestKafkaConsumerFactory,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    private val kafkaConsumer =
        consumerFactory.createVPAConsumer<AnalyticControlRequest>(kafkaProducerTopics.vpaAnalyticControlRequest)

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should properly enable new analytics for stream`() {
        // Given
        val analyticsNotPresentFromStart = analyticsLicensesMap.keys.random()
        val analyticsPresentEnabledFromStart = analyticsLicensesMap.keys - analyticsNotPresentFromStart
        val (streamId, vpaBoxId, basicVpaStreamData) = createStreamReturningBasicData(
            selectedAnalytics = analyticsPresentEnabledFromStart,
            analyticsForVpaBox = analyticsLicensesMap.keys
        )
        assertAnalyticsNotPresentInDB(streamId, analyticsNotPresentFromStart)

        val expectedAnalyticControlRequestForCreation = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = analyticsPresentEnabledFromStart.associateWith { createDefaultAnalyticsSettings(it) }
        )
        val expectedAnalyticControlRequestAfterEnablingAnalytics = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = (analyticsPresentEnabledFromStart + analyticsNotPresentFromStart)
                .associateWith { createDefaultAnalyticsSettings(it) }
        )
        val remainingAnalyticsBeforeStateUpdate = RestCalls.getRemainingAvailableAnalytics()
        val expectedRemainingAnalyticsAfterUpdate =
            remainingAnalyticsBeforeStateUpdate.copyChangingCountForAnalytics(analyticsNotPresentFromStart) { it - 1 }

        // When
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsNotPresentFromStart,
            newEnabled = true
        )
        val remainingAnalyticsAfterStateUpdate = RestCalls.getRemainingAvailableAnalytics()

        // Then
        assertAnalyticsStateInDB(streamId, analyticsNotPresentFromStart, expectedEnabled = true)
        assertProperAnalyticsRequestsSent(
            vpaStreamId = basicVpaStreamData.vpaStreamId,
            expectedRequestAfterCreation = expectedAnalyticControlRequestForCreation,
            expectedRequestAfterSwitchingAnalyticsState = expectedAnalyticControlRequestAfterEnablingAnalytics
        )
        assertThat(remainingAnalyticsAfterStateUpdate).isEqualTo(expectedRemainingAnalyticsAfterUpdate)
    }

    @Test
    fun `should properly disable enabled analytics for stream`() {
        // Given
        val analyticsEnabledFromStart = analyticsLicensesMap.keys
        val analyticsTypeToDisable = analyticsEnabledFromStart.random()
        val (streamId, vpaBoxId, basicVpaStreamData) = createStreamReturningBasicData(
            selectedAnalytics = analyticsEnabledFromStart,
            analyticsForVpaBox = analyticsLicensesMap.keys
        )
        assertAnalyticsStateInDB(streamId, analyticsTypeToDisable, expectedEnabled = true)

        val expectedAnalyticControlRequestForCreation = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = analyticsEnabledFromStart.associateWith { createDefaultAnalyticsSettings(it) }
        )
        val expectedAnalyticControlRequestAfterEnablingAnalytics = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = (analyticsEnabledFromStart - analyticsTypeToDisable)
                .associateWith { createDefaultAnalyticsSettings(it) }
        )
        val remainingAnalyticsBeforeStateUpdate = RestCalls.getRemainingAvailableAnalytics()
        val expectedRemainingAnalyticsAfterUpdate =
            remainingAnalyticsBeforeStateUpdate.copyChangingCountForAnalytics(analyticsTypeToDisable) { it + 1 }

        // When
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsTypeToDisable,
            newEnabled = false
        )
        val remainingAnalyticsAfterStateUpdate = RestCalls.getRemainingAvailableAnalytics()

        // Then
        assertAnalyticsStateInDB(streamId, analyticsTypeToDisable, expectedEnabled = false)
        assertProperAnalyticsRequestsSent(
            vpaStreamId = basicVpaStreamData.vpaStreamId,
            expectedRequestAfterCreation = expectedAnalyticControlRequestForCreation,
            expectedRequestAfterSwitchingAnalyticsState = expectedAnalyticControlRequestAfterEnablingAnalytics
        )
        assertThat(remainingAnalyticsAfterStateUpdate).isEqualTo(expectedRemainingAnalyticsAfterUpdate)
    }

    @Test
    fun `should properly re-enable disabled analytics preserving its original state`() {
        // Given
        val analyticsEnabledFromStart = analyticsLicensesMap.keys
        val analyticsTypeToReEnable = analyticsEnabledFromStart.random()
        val streamId = createStreamReturningBasicData(
            selectedAnalytics = analyticsEnabledFromStart,
            analyticsForVpaBox = analyticsLicensesMap.keys
        ).streamId
        val analyticsFromDB = analyticsRepository.findByStreamIdAndType(streamId, analyticsTypeToReEnable)!!
        val originalSettings = analyticsFromDB.toAnalyticsSettingsDTO()

        // When
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsTypeToReEnable,
            newEnabled = false
        )
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsTypeToReEnable,
            newEnabled = true
        )
        val analyticsFromDBAfterReEnabling =
            analyticsRepository.findByStreamIdAndType(streamId, analyticsTypeToReEnable)!!
        val analyticsSettingsAfterReEnabling = analyticsFromDBAfterReEnabling.toAnalyticsSettingsDTO()

        // Then
        assertThat(analyticsFromDBAfterReEnabling.enabled).isTrue()
        assertThat(analyticsFromDBAfterReEnabling).isEqualTo(analyticsFromDB)
        assertThat(originalSettings).isEqualTo(analyticsSettingsAfterReEnabling)
    }

    @Test
    fun `should not trigger new AnalyticsControl nor reserve license when trying to enable already enabled analytics`() {
        // Given
        val analyticsEnabledFromStart = analyticsLicensesMap.keys
        val (streamId, vpaBoxId, basicVpaStreamData) = createStreamReturningBasicData(
            selectedAnalytics = analyticsEnabledFromStart,
            analyticsForVpaBox = analyticsLicensesMap.keys
        )
        val expectedAnalyticControlRequestForCreation = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = analyticsEnabledFromStart.associateWith { createDefaultAnalyticsSettings(it) }
        )
        val remainingAnalyticsBeforeTriggeringEnabling = RestCalls.getRemainingAvailableAnalytics()

        // When
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsEnabledFromStart.random(),
            newEnabled = true
        )
        val remainingAnalyticsAfterStateUpdate = RestCalls.getRemainingAvailableAnalytics()

        // Then
        assertSingleAnalyticsRequestSent(
            vpaStreamId = basicVpaStreamData.vpaStreamId,
            expectedRequest = expectedAnalyticControlRequestForCreation
        )
        assertThat(remainingAnalyticsAfterStateUpdate).isEqualTo(remainingAnalyticsBeforeTriggeringEnabling)
    }

    @Test
    fun `should not trigger new AnalyticsControl nor release license reservation when trying to disable already disabled analytics`() {
        // Given
        val analyticsEnabledFromStart = analyticsLicensesMap.keys
        val analyticsTypeToDisable = analyticsEnabledFromStart.random()
        val (streamId, vpaBoxId, basicVpaStreamData) = createStreamReturningBasicData(
            selectedAnalytics = analyticsEnabledFromStart,
            analyticsForVpaBox = analyticsLicensesMap.keys
        )

        val expectedAnalyticControlRequestForCreation = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = analyticsEnabledFromStart.associateWith { createDefaultAnalyticsSettings(it) }
        )
        val expectedAnalyticControlRequestAfterDisablingAnalytics = createExpectedKafkaAnalyticControlRequest(
            basicVpaStreamData = basicVpaStreamData,
            vpaBoxId = vpaBoxId,
            expectedSettings = (analyticsEnabledFromStart - analyticsTypeToDisable)
                .associateWith { createDefaultAnalyticsSettings(it) }
        )

        // When
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsTypeToDisable,
            newEnabled = false
        )
        val remainingAnalyticsAfterFirstDisabling = RestCalls.getRemainingAvailableAnalytics()
        RestCalls.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsTypeToDisable,
            newEnabled = false
        )
        val remainingAnalyticsAfterSecondDisabling = RestCalls.getRemainingAvailableAnalytics()

        // Then
        assertProperAnalyticsRequestsSent(
            vpaStreamId = basicVpaStreamData.vpaStreamId,
            expectedRequestAfterCreation = expectedAnalyticControlRequestForCreation,
            expectedRequestAfterSwitchingAnalyticsState = expectedAnalyticControlRequestAfterDisablingAnalytics
        )
        assertThat(remainingAnalyticsAfterFirstDisabling).isEqualTo(remainingAnalyticsAfterSecondDisabling)
    }

    private fun assertProperAnalyticsRequestsSent(
        vpaStreamId: String,
        expectedRequestAfterCreation: AnalyticControlRequest,
        expectedRequestAfterSwitchingAnalyticsState: AnalyticControlRequest
    ) {
        await.atMost(5.seconds).untilCompleted {
            val sentAnalyticsRequests = kafkaConsumer.getUpdatedRecords()
            val messagesForStream = sentAnalyticsRequests.filter { it.streams.keys == setOf(vpaStreamId) }
            assertThat(messagesForStream).hasSize(2)
            val (messageOnCreation, messageOnEnablingAnalytics) = messagesForStream

            assertMatchingAnalyticControls(messageOnCreation, expectedRequestAfterCreation)
            assertMatchingAnalyticControls(messageOnEnablingAnalytics, expectedRequestAfterSwitchingAnalyticsState)
        }
    }

    private fun assertSingleAnalyticsRequestSent(
        vpaStreamId: String,
        expectedRequest: AnalyticControlRequest
    ) {
        await.atMost(5.seconds).untilCompleted {
            val sentAnalyticsRequests = kafkaConsumer.getUpdatedRecords()
            val messagesForStream = sentAnalyticsRequests.filter { it.streams.keys == setOf(vpaStreamId) }
            assertThat(messagesForStream).singleElement()
            assertMatchingAnalyticControls(messagesForStream.single(), expectedRequest)
        }
    }

    private fun assertAnalyticsStateInDB(streamId: String, type: AnalyticsType, expectedEnabled: Boolean) {
        val analyticsFromDB = analyticsRepository.findByStreamIdAndType(streamId, type)!!
        assertThat(analyticsFromDB.enabled).isEqualTo(expectedEnabled)
    }

    private fun assertAnalyticsNotPresentInDB(streamId: String, type: AnalyticsType) {
        val analyticsFromDB = analyticsRepository.findByStreamIdAndType(streamId, type)
        assertThat(analyticsFromDB).isNull()
    }

    private fun createStreamReturningBasicData(
        selectedAnalytics: Iterable<AnalyticsType>,
        analyticsForVpaBox: Iterable<AnalyticsType>
    ): CreatedStreamData {
        val vpaBox = simpleStreamCreationSetup.prepareVpaBox(analyticsForVpaBox)
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = UUID.randomUUID().toString(),
            streamUrl = UUID.randomUUID().toString(),
            selectedAnalytics = selectedAnalytics
        )
        return CreatedStreamData(
            streamId = streamResponse.id,
            vpaBoxId = vpaBox.id,
            basicVpaStreamData = streamResponse.toBasicVpaStreamData(restreamerUrl)
        )
    }

    private data class CreatedStreamData(
        val streamId: String,
        val vpaBoxId: UUID,
        val basicVpaStreamData: BasicVpaStreamData
    )

    private inline fun AvailableAnalyticsDTO.copyChangingCountForAnalytics(
        analyticsType: AnalyticsType,
        oldCountMapping: (Int) -> Int
    ) = AvailableAnalyticsDTO(
        availableAnalyticsLicenses.toMutableMap().apply {
            compute(analyticsType) { oldValue -> oldCountMapping(oldValue!!) }
        }
    )
}
