package com.noctuai.standalone.service.mqtt.processor

import com.noctuai.commons.dto.BoundingBoxDTO
import com.noctuai.commons.dto.PointDTO
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.types.BoundingBox
import com.noctuai.commons.types.Point
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.model.PPEMissingItemMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.processor.PPEMqttEventProcesor
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

private const val MOCKED_PPE_ALARMING_TOPIC = "PPEAlarmingTopicMock"

class PPEMqttEventProcesorTest {
    private val preConfiguredMqttClient = mockk<PreConfiguredMqttClient>(relaxUnitFun = true)
    private val alarmingTopics = mockk<AnalyticsAlarmingTopics> {
        every { ppe } returns MOCKED_PPE_ALARMING_TOPIC
    }
    private val streamSimpleDataService = mockk<StreamSimpleDataService>()

    private val tested = PPEMqttEventProcesor(
        mqttClient = preConfiguredMqttClient,
        alarmingTopics = alarmingTopics,
        streamSimpleDataService = streamSimpleDataService
    )

    @Test
    fun `should invoke mqtt client with proper data when processing PPEEventData`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val mockedStreamName = "mockedStreamName"
        every { streamSimpleDataService.getStreamName(streamId) } returns mockedStreamName
        val eventData = createRandomPPEEventData(streamId)
        val expectedPPEEvent = createExpectedPPEMissingItemEventDTO(eventData, mockedStreamName)

        // When
        tested.processEvent(eventData)

        // Then
        verify {
            preConfiguredMqttClient.publishUsingDefaultConfig(
                topic = MOCKED_PPE_ALARMING_TOPIC,
                message = expectedPPEEvent
            )
        }
    }

    private fun createRandomPPEEventData(streamId: String) = PPEEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = streamId,
        missingItemType = PPETrackedItem.entries.random(),
        personId = UUID.randomUUID().toString(),
        detectionBox = BoundingBox(
            topLeft = Point(
                x = Random.nextDouble(0.0, 1.0),
                y = Random.nextDouble(0.0, 1.0)
            ),
            bottomRight = Point(
                x = Random.nextDouble(0.0, 1.0),
                y = Random.nextDouble(0.0, 1.0)
            )
        ),
        personDetectionConfidence = Random.nextFloat(),
        itemDetectionConfidence = Random.nextFloat(),
        telemetryTimestamp = OffsetDateTime.now(),
        id = UUID.randomUUID()
    )

    private fun createExpectedPPEMissingItemEventDTO(
        eventData: PPEEventData,
        mockedStreamName: String
    ) = PPEMissingItemMqttEventDTO(
        streamName = mockedStreamName,
        missingItemType = eventData.missingItemType,
        personId = eventData.personId,
        detectionBox = BoundingBoxDTO(
            topLeft = PointDTO(
                x = eventData.detectionBox.topLeft.x.toOutputBigDecimal(),
                y = eventData.detectionBox.topLeft.y.toOutputBigDecimal()
            ),
            bottomRight = PointDTO(
                x = eventData.detectionBox.bottomRight.x.toOutputBigDecimal(),
                y = eventData.detectionBox.bottomRight.y.toOutputBigDecimal()
            )
        ),
        personDetectionConfidence = eventData.personDetectionConfidence.toOutputBigDecimal(),
        itemDetectionConfidence = eventData.itemDetectionConfidence.toOutputBigDecimal(),
        timestamp = eventData.telemetryTimestamp
    )
}
