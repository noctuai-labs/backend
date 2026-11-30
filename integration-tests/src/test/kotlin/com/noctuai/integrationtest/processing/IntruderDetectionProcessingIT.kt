package com.noctuai.integrationtest.processing

import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.ignoringTimeOffsets
import com.noctuai.commons.utils.pollDelay
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.commons.utils.untilNotThrows
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.integrationtest.collection.createIntruderDetectionTelemetriesWithFixedResult
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.TestVpaKafkaTemplate
import com.noctuai.integrationtest.util.kafka.createAlarmingEventConsumer
import com.noctuai.integrationtest.util.mqtt.MqttConsumerFactory
import com.noctuai.integrationtest.util.mqtt.createConsumer
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.event.kafka.model.IntruderDetectionKafkaEventDTO
import com.noctuai.standalone.service.event.mqtt.model.IntruderDetectionMqttEventDTO
import com.noctuai.standalone.webapp.model.IntruderDetectionMetadataDTO
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = listOf(AnalyticsType.IntruderDetection.toAnalyticsLicenseDTO(10))
)

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class IntruderDetectionProcessingIT(
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val testVpaKafkaTemplate: TestVpaKafkaTemplate,
    alarmingTopics: AnalyticsAlarmingTopics,
    kafkaConsumerFactory: TestKafkaConsumerFactory,
    mqttConsumerFactory: MqttConsumerFactory,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {
    private val intruderDetectionMqttConsumer =
        mqttConsumerFactory.createConsumer<IntruderDetectionMqttEventDTO>(alarmingTopics.intruderDetection)

    private val intruderDetectionKafkaConsumer =
        kafkaConsumerFactory.createAlarmingEventConsumer<IntruderDetectionKafkaEventDTO>()

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should properly process intruder detection telemetries, send relevant events and retrieve proper metadata`() {
        // Given
        simpleStreamCreationSetup.prepareVpaBox(AnalyticsType.IntruderDetection)
        val streamResponse =
            simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(listOf(AnalyticsType.IntruderDetection))
        val delayTimeSeconds = AnalyticsEventingSettings.DEFAULT_MIN_EVENT_SECONDS
        val detectionThreshold = IntruderDetectionAnalytics.DEFAULT_INTRUDER_DETECTION_THRESHOLD
        val fixedConfidence = randomFloat(detectionThreshold.toFloat(), 1f)

        val telemetries = createIntruderDetectionTelemetriesWithFixedResult(
            vpaStreamId = streamResponse.vpaStreamId,
            numberOfTelemetries = delayTimeSeconds + 1,
            fixedConfidence = fixedConfidence
        )
        val expectedMetadataJustBeforePassingDelayTime = IntruderDetectionMetadataDTO(
            isIntrusionDetected = false,
            detectionConfidence = fixedConfidence.toOutputBigDecimal(),
            numberOfPeopleOnFrame = telemetries[telemetries.lastIndex - 1].getNumberOfPeopleOnFrame()
        )

        val expectedMetadataAfterProcessing = expectedMetadataJustBeforePassingDelayTime.copy(
            isIntrusionDetected = true,
            numberOfPeopleOnFrame = telemetries.last().getNumberOfPeopleOnFrame()
        )

        val expectedMqttEventAfterProcessing = IntruderDetectionMqttEventDTO(
            streamId = streamResponse.id,
            streamName = streamResponse.name,
            timestamp = telemetries.last().timestamp,
            detectionConfidence = fixedConfidence.toOutputBigDecimal(),
            intruderDetectionThreshold = detectionThreshold.toOutputBigDecimal()
        )

        val expectedKafkaEventAfterProcessing = IntruderDetectionKafkaEventDTO(
            alarmId = UUID.randomUUID().toString(),
            state = ActiveAlarmingEventState.NEW,
            streamId = streamResponse.id,
            vpaStreamId = streamResponse.vpaStreamId,
            telemetryTimestamp = telemetries.last().timestamp,
            detectionConfidence = fixedConfidence.toOutputBigDecimal(),
            detectionThreshold = detectionThreshold.toOutputBigDecimal()
        )

        // When
        telemetries.dropLast(1).forEach {
            testVpaKafkaTemplate.sendTelemetryEvent(it)
        }
        val metadataJustBeforePassingDelayTime = await.atMost(5.seconds).untilNotThrows {
            getIntruderDetectionMetadata(streamId = streamResponse.id)
        }
        testVpaKafkaTemplate.sendTelemetryEvent(telemetries.last())

        // Then
        assertThat(metadataJustBeforePassingDelayTime).isEqualTo(expectedMetadataJustBeforePassingDelayTime)
        await.atMost(5.seconds).pollDelay(100.milliseconds).untilCompleted {
            val metadataAfterProcessing = getIntruderDetectionMetadata(streamResponse.id)
            assertThat(metadataAfterProcessing).isEqualTo(expectedMetadataAfterProcessing)
            assertProperMqttEventSent(expectedMqttEventAfterProcessing)
            assertProperKafkaEventSent(expectedKafkaEventAfterProcessing)
        }
    }

    private fun VPATelemetryDTO.getNumberOfPeopleOnFrame() = with(analytics.intruderDetection!!.value) {
        intruders.size + others.size
    }

    private fun assertProperMqttEventSent(expectedEvent: IntruderDetectionMqttEventDTO) {
        val mqttEventsAfterProcessing = intruderDetectionMqttConsumer.getCurrentEvents()
        assertThat(mqttEventsAfterProcessing)
            .singleElement()
            .usingRecursiveComparison()
            .ignoringTimeOffsets()
            .isEqualTo(expectedEvent)
    }

    private fun assertProperKafkaEventSent(expectedEvent: IntruderDetectionKafkaEventDTO) {
        val kafkaEventsAfterProcessing = intruderDetectionKafkaConsumer.getUpdatedRecords()
        assertThat(kafkaEventsAfterProcessing)
            .singleElement()
            .usingRecursiveComparison()
            .ignoringTimeOffsets()
            .ignoringFields(IntruderDetectionKafkaEventDTO::alarmId.name)
            .isEqualTo(expectedEvent)
    }

    private fun getIntruderDetectionMetadata(streamId: String) =
        RestCalls.getAnalyticsMetadata<IntruderDetectionMetadataDTO>(
            streamId = streamId,
            analyticsType = AnalyticsType.IntruderDetection
        )
}
