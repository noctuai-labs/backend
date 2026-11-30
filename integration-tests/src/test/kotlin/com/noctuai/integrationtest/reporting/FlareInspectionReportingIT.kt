package com.noctuai.integrationtest.reporting

import com.ninjasquad.springmockk.SpykBean
import com.noctuai.commons.dto.FlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.analytics.settings.AlarmingAnalyticsSettingsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.pollInterval
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventType
import com.noctuai.integrationtest.collection.createFlareInspectionTelemetriesWithFixedResult
import com.noctuai.integrationtest.collection.createRandomFlareInspectionValueDTO
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.LicenseSkippingSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.kafka.TestVpaKafkaTemplate
import com.noctuai.standalone.service.config.PreConfiguredMqttClient
import com.noctuai.standalone.service.config.ReportingTopics
import com.noctuai.standalone.service.event.mqtt.model.FlareInspectionReportingMqttEventDTO
import io.mockk.MockKVerificationScope
import io.mockk.verifyAll
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Import(SimpleStreamCreationSetup::class)
@TestPropertySource(
    properties = [
        "application.eventing.reporting.housekeeping.initial-delay-seconds=0",
        "application.eventing.reporting.persistence.batch-save-interval-millis=100"
    ]
)
class FlareInspectionReportingIT(
    fullIntegrationSetup: FullIntegrationSetup,
    @SpykBean private val mqttClient: PreConfiguredMqttClient,
    private val testVpaKafkaTemplate: TestVpaKafkaTemplate,
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val reportingTopics: ReportingTopics,
    private val licenseSkippingSetup: LicenseSkippingSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    // TODO fixme some kind of race condition - test is not deterministic
    @Test
    @Disabled
    fun `should correctly dispatch reporting events for telemetries within time frame with fixed data`() {
        // Given
        simpleStreamCreationSetup.prepareVpaBox(AnalyticsType.FlareInspection)
        licenseSkippingSetup.mockAvailableAnalytics(AnalyticsType.FlareInspection)
        val streamResponse = simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            selectedAnalytics = listOf(AnalyticsType.FlareInspection)
        )
        licenseSkippingSetup.mockAnalyticsForStream(streamResponse.id, AnalyticsType.FlareInspection)
        val fixedTelemetryFlareInspectionValue = createRandomFlareInspectionValueDTO(10)
        val initialTimestamp = OffsetDateTime.now()
        val analysedTimeFrameSeconds = 10
        val cumulativeEventOccurrenceFractionThreshold = Random.nextFloat().toBigDecimal()
        val analysisIntervalSeconds = 3
        setupEventingSettings(
            streamId = streamResponse.id,
            analysedTimeFrameSeconds = analysedTimeFrameSeconds,
            cumulativeEventOccurrenceFractionThreshold = cumulativeEventOccurrenceFractionThreshold,
            analysisIntervalSeconds = analysisIntervalSeconds
        )
        val fireThreshold = randomFloat(0.1f, 0.9f).toOutputBigDecimal()
        val smokeThreshold = randomFloat(0.1f, 0.9f).toOutputBigDecimal()
        triggerFlareAnalyticsThresholdsUpdate(streamResponse.id, fireThreshold, smokeThreshold)
        val oldTelemetries = createFlareInspectionTelemetriesWithFixedResult(
            numberOfTelemetries = analysedTimeFrameSeconds,
            streamId = streamResponse.id,
            vpaStreamId = streamResponse.vpaStreamId,
            fixedFlareInspectionValue = fixedTelemetryFlareInspectionValue,
            initialTimestamp = initialTimestamp.minusSeconds(analysedTimeFrameSeconds + 30L),
            timeIncrementBetweenTelemetries = 1.seconds
        )
        val newTelemetries = createFlareInspectionTelemetriesWithFixedResult(
            numberOfTelemetries = analysedTimeFrameSeconds,
            streamId = streamResponse.id,
            vpaStreamId = streamResponse.vpaStreamId,
            fixedFlareInspectionValue = fixedTelemetryFlareInspectionValue,
            initialTimestamp = initialTimestamp,
            timeIncrementBetweenTelemetries = 1.seconds
        )
        val allTelemetries = oldTelemetries + newTelemetries
        val expectedReportingEventsData = createExpectedEvents(
            fixedTelemetryFlareInspectionValue = fixedTelemetryFlareInspectionValue,
            fireThreshold = fireThreshold,
            smokeThreshold = smokeThreshold
        )

        // When
        allTelemetries.forEach { testVpaKafkaTemplate.sendTelemetryEvent(it) }

        // Then
        await.atMost(analysisIntervalSeconds.seconds * 3).pollInterval(200.milliseconds).untilCompleted {
            verifyAll {
                expectedReportingEventsData.forEach { eventData ->
                    mqttClient.publishUsingDefaultConfig(
                        topic = reportingTopics.flareInspection,
                        message = flareInspectionReportingEventDTOMatcher(
                            analysisIntervalSeconds = analysisIntervalSeconds,
                            eventData = eventData,
                            streamId = streamResponse.id,
                            fireThreshold = fireThreshold,
                            smokeThreshold = smokeThreshold
                        )
                    )
                }
            }
        }
    }

    private fun MockKVerificationScope.flareInspectionReportingEventDTOMatcher(
        analysisIntervalSeconds: Int,
        eventData: ExpectedEventData,
        streamId: String,
        fireThreshold: BigDecimal,
        smokeThreshold: BigDecimal
    ) = match<FlareInspectionReportingMqttEventDTO> {
        it.analysisIntervalSeconds == analysisIntervalSeconds &&
            it.eventType == eventData.eventType &&
            it.streamId == streamId &&
            it.currentFireThreshold.compareTo(fireThreshold) == 0 &&
            it.currentSmokeThreshold.compareTo(smokeThreshold) == 0
    }

    private fun createExpectedEvents(
        fixedTelemetryFlareInspectionValue: TelemetryFlareInspectionValueDTO,
        fireThreshold: BigDecimal,
        smokeThreshold: BigDecimal
    ): List<ExpectedEventData> {
        val expectedFireNotDetectedEvents = fixedTelemetryFlareInspectionValue.monitoringZones
            .filter { (_, value) -> value.fire.confidence < fireThreshold.toFloat() }
            .map { (zoneId, _) ->
                ExpectedEventData(zoneId, FlareInspectionEventType.FIRE_NOT_DETECTED)
            }

        val expectedSmokeDetectedEvents = fixedTelemetryFlareInspectionValue.monitoringZones
            .filter { (_, value) -> value.smoke.confidence >= smokeThreshold.toFloat() }
            .map { (zoneId, _) ->
                ExpectedEventData(zoneId, FlareInspectionEventType.SMOKE_DETECTED)
            }
        return expectedFireNotDetectedEvents + expectedSmokeDetectedEvents
    }

    private fun triggerFlareAnalyticsThresholdsUpdate(
        streamId: String,
        fireThreshold: BigDecimal,
        smokeThreshold: BigDecimal
    ) {
        RestCalls.updateAnalytics<FlareInspectionAnalyticsDTO>(
            streamId = streamId,
            analyticsUpdateDTO = FlareInspectionAnalyticsUpdateDTO(
                fireThreshold = fireThreshold,
                smokeThreshold = smokeThreshold,
                monitoringZones = emptyList()
            )
        )
    }

    private fun setupEventingSettings(
        streamId: String,
        analysedTimeFrameSeconds: Int,
        cumulativeEventOccurrenceFractionThreshold: BigDecimal,
        analysisIntervalSeconds: Int
    ) {
        RestCalls.updateAnalyticsEventingSettings(
            streamId = streamId,
            analyticsType = AnalyticsType.FlareInspection,
            settings = createAnalyticsSettingsDTOForReporting(
                analysedTimeFrameSeconds = analysedTimeFrameSeconds,
                cumulativeEventOccurrenceFractionThreshold = cumulativeEventOccurrenceFractionThreshold,
                analysisIntervalSeconds = analysisIntervalSeconds
            )
        )
    }

    private fun createAnalyticsSettingsDTOForReporting(
        analysedTimeFrameSeconds: Int,
        cumulativeEventOccurrenceFractionThreshold: BigDecimal,
        analysisIntervalSeconds: Int
    ) = AnalyticsEventingSettingsDTO(
        delayTimeSeconds = 99,
        reportingSettings = ReportingAnalyticsSettingsDTO(
            analysedTimeFrameSeconds = analysedTimeFrameSeconds,
            isEnabled = true,
            cumulativeEventOccurrenceTime = cumulativeEventOccurrenceFractionThreshold,
            analysisIntervalSeconds = analysisIntervalSeconds
        ),
        alarmingSettings = AlarmingAnalyticsSettingsDTO(nextEventCooldownSeconds = 0, isEnabled = false)
    )

    private data class ExpectedEventData(val zoneId: String, val eventType: FlareInspectionEventType)
}
