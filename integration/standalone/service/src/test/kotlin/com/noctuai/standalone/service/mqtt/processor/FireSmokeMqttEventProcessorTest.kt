package com.noctuai.standalone.service.mqtt.processor

import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeValue
import com.noctuai.standalone.service.config.AnalyticsAlarmingTopics
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.event.mqtt.extension.toMqttEventDTO
import com.noctuai.standalone.service.event.mqtt.processor.FireSmokeMqttEventProcessor
import com.noctuai.standalone.service.service.stream.StreamSimpleDataService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.commons.lang3.RandomStringUtils
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID

private const val MOCKED_FIRE_SMOKE_ALARMING_TOPIC = "FireSmokeAlarmingTopicMock"
private val FIRE_SMOKE_EVENT_TYPES = listOf(FireSmokeEventType.FIRE, FireSmokeEventType.SMOKE)

class FireSmokeMqttEventProcessorTest {
    private val streamSimpleDataService = mockk<StreamSimpleDataService>()
    private val preConfiguredMqttClient = mockk<PreConfiguredMqttClient>(relaxUnitFun = true)
    private val alarmingTopics = mockk<AnalyticsAlarmingTopics> {
        every { fireSmoke } returns MOCKED_FIRE_SMOKE_ALARMING_TOPIC
    }

    private val tested = FireSmokeMqttEventProcessor(
        streamSimpleDataService = streamSimpleDataService,
        mqttClient = preConfiguredMqttClient,
        analyticsAlarmingTopics = alarmingTopics
    )

    @Test
    fun `should invoke mqtt client with proper data when processing FireSmokeEventData`() {
        // When
        val mockedStreamId = UUID.randomUUID().toString()
        val eventData = createFireSmokeEventData(mockedStreamId)
        val mockedStreamName = RandomStringUtils.randomAlphabetic(10)
        val expectedFireSmokeEventDTO = eventData.toMqttEventDTO(mockedStreamName)
        every { streamSimpleDataService.getStreamName(mockedStreamId) } returns mockedStreamName

        // When
        tested.processEvent(eventData)

        // Then
        verify {
            preConfiguredMqttClient.publishUsingDefaultConfig(
                topic = MOCKED_FIRE_SMOKE_ALARMING_TOPIC,
                message = expectedFireSmokeEventDTO
            )
        }
    }

    private fun createFireSmokeEventData(mockedStreamId: String) = FireSmokeEventData(
        alarmId = UUID.randomUUID().toString(),
        state = ActiveAlarmingEventState.NEW,
        streamId = mockedStreamId,
        eventType = FIRE_SMOKE_EVENT_TYPES.random(),
        telemetry = createRandomFireSmokeTelemetry(mockedStreamId)
    )

    private fun createRandomFireSmokeTelemetry(
        streamId: String,
        timestamp: OffsetDateTime = OffsetDateTime.now()
    ): FireSmokeTelemetry {
        val fireThreshold = randomFloat(0.1f, 0.9f)
        val smokeThreshold = randomFloat(0.1f, 0.9f)
        return FireSmokeTelemetry(
            streamId = streamId,
            timestamp = timestamp,
            analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
            fire = FireSmokeValue(
                status = TelemetryFireSmokeStatus.entries.random(),
                confidence = randomFloat(0.1f, 0.9f)
            ),
            smoke = FireSmokeValue(
                status = TelemetryFireSmokeStatus.entries.random(),
                confidence = randomFloat(0.1f, 0.9f)
            ),
            settings = TelemetryFireSmokeSettingsDTO(
                fireThreshold = fireThreshold.toOutputBigDecimal(),
                smokeThreshold = smokeThreshold.toOutputBigDecimal()
            )
        )
    }
}
