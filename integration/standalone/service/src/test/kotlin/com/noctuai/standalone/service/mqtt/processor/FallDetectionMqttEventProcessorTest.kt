package com.noctuai.standalone.service.mqtt.processor

import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionItem
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import com.noctuai.eventprocessor.service.falldetection.FallDetectionSmoothingResult
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.model.FallDetectionMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.processor.FallDetectionMqttEventProcessor
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

private const val MOCKED_FALL_DETECTION_ALARMING_TOPIC = "FallDetectionAlarmingTopicMock"

class FallDetectionMqttEventProcessorTest {
    private val preConfiguredMqttClient = mockk<PreConfiguredMqttClient>(relaxUnitFun = true)
    private val alarmingTopics = mockk<AnalyticsAlarmingTopics> {
        every { fallDetection } returns MOCKED_FALL_DETECTION_ALARMING_TOPIC
    }
    private val streamSimpleDataService = mockk<StreamSimpleDataService>()

    private val tested = FallDetectionMqttEventProcessor(
        mqttClient = preConfiguredMqttClient,
        alarmingTopics = alarmingTopics,
        streamSimpleDataService = streamSimpleDataService
    )

    @Test
    fun `should invoke mqtt client with proper data when processing FallDetectionEventData`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val mockedStreamName = "mockedStreamName"
        every { streamSimpleDataService.getStreamName(streamId) } returns mockedStreamName
        val telemetry = createRandomFallDetectionTelemetry(streamId = streamId)
        val eventData = FallDetectionEventData(
            alarmId = UUID.randomUUID().toString(),
            state = ActiveAlarmingEventState.entries.random(),
            streamId = streamId,
            telemetry = telemetry,
            smoothingResult = createRandomFallDetectionSmoothingResult(telemetryTimestamp = telemetry.timestamp)
        )
        val expectedFallDetectionEvent = createExpectedFallDetectionEventDTO(
            eventData = eventData,
            mockedStreamName = mockedStreamName
        )

        // When
        tested.processEvent(eventData)

        // Then
        verify {
            preConfiguredMqttClient.publishUsingDefaultConfig(
                topic = MOCKED_FALL_DETECTION_ALARMING_TOPIC,
                message = expectedFallDetectionEvent
            )
        }
    }

    private fun createExpectedFallDetectionEventDTO(
        eventData: FallDetectionEventData,
        mockedStreamName: String
    ) = FallDetectionMqttEventDTO(
        streamId = eventData.streamId,
        streamName = mockedStreamName,
        fallThreshold = eventData.smoothingResult.detectionThreshold.toOutputBigDecimal(),
        isFallDetected = eventData.smoothingResult.isFallDetected,
        fallConfidence = eventData.smoothingResult.currentFallConfidence.toOutputBigDecimal(),
        numberOfPeopleOnFrame = eventData.telemetry.detectedPeople.size,
        timestamp = eventData.telemetry.timestamp
    )
}

private fun createRandomFallDetectionSmoothingResult(telemetryTimestamp: OffsetDateTime): FallDetectionSmoothingResult {
    val fallConfidence = Random.nextFloat()
    val isFallDetected = Random.nextBoolean()
    val fallThreshold = when (isFallDetected) {
        true -> randomFloat(0f, fallConfidence)
        false -> randomFloat(fallConfidence, 1f)
    }
    return FallDetectionSmoothingResult(
        currentFallConfidence = fallConfidence,
        detectionThreshold = fallThreshold,
        telemetryTimestamp = telemetryTimestamp
    )
}

private fun createRandomFallDetectionTelemetry(
    timestamp: OffsetDateTime = OffsetDateTime.now(),
    streamId: String = UUID.randomUUID().toString()
) = FallDetectionTelemetry(
    streamId = streamId,
    detectedPeople = List(Random.nextInt(1, 10)) {
        FallDetectionItem(
            fallConfidence = Random.nextFloat(),
            bbox = createRandomBoundingBox()
        )
    },
    timestamp = timestamp
)
