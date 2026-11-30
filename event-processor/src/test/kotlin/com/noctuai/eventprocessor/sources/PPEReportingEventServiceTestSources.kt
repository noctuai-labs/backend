package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AlarmingAnalyticsSettingsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.enums.EventType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.collection.createTestPPEDetectionSettings
import com.noctuai.eventprocessor.model.PPEAnalyticsAnalyticsDetectionSettingsCache
import com.noctuai.persistence.generators.TelemetryProvider
import com.noctuai.persistence.model.analytics.Telemetry
import org.junit.jupiter.api.Named
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

object PPEReportingEventServiceTestSources {

    fun ppeReportingTestSource() = listOf(
        eventSentAfter60secondsMissingVestForPPE(),
        eventSentAfter60secondsMissingVestAndHatForPPE(),
        eventSentAfter60secondsMissingVestForPPEHatNotTracked(),
        eventSentAfter60secondsMissingHatForPPEVestNotTracked()
    )

    private fun eventSentAfter60secondsMissingVestAndHatForPPE(): Named<PPEReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = AnalyticsEventingSettingsDTO(
            delayTimeSeconds = 5,
            alarmingSettings = AlarmingAnalyticsSettingsDTO(
                isEnabled = true,
                nextEventCooldownSeconds = 5
            ),
            reportingSettings = ReportingAnalyticsSettingsDTO(
                isEnabled = true,
                analysedTimeFrameSeconds = 60,
                analysisIntervalSeconds = 4,
                cumulativeEventOccurrenceTime = BigDecimal("0.45")
            )
        )
        val initialTimestamp = OffsetDateTime.now()
        val newestTelemetryTimestamp = initialTimestamp.minusSeconds(10)
        val oldestTelemetryTimestamp = initialTimestamp.minusSeconds(60)

        val telemetryDatas = listOf(
            Telemetry(
                streamId = streamId,
                timestamp = oldestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = oldestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.2f,
                                    vestConfidence = 0.8f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(50),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(50),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.7f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(40),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(40),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.1f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(30),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(30),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.3f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(20),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(20),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.1f,
                                    vestConfidence = 0.2f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = newestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = newestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.9f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            PPEReportingEventTestResult(
                eventType = EventType.MISSING_VEST,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            ),
            PPEReportingEventTestResult(
                eventType = EventType.MISSING_HARD_HAT,
                cumulatedTimeOccurredSeconds = 50,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = PPEReportingEventTestSource(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = createTestPPEDetectionSettings(),
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsMissingHatForPPEVestNotTracked(): Named<PPEReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = AnalyticsEventingSettingsDTO(
            delayTimeSeconds = 5,
            alarmingSettings = AlarmingAnalyticsSettingsDTO(
                isEnabled = true,
                nextEventCooldownSeconds = 5
            ),
            reportingSettings = ReportingAnalyticsSettingsDTO(
                isEnabled = true,
                analysedTimeFrameSeconds = 60,
                analysisIntervalSeconds = 4,
                cumulativeEventOccurrenceTime = BigDecimal("0.45")
            )
        )
        val initialTimestamp = OffsetDateTime.now()
        val newestTelemetryTimestamp = initialTimestamp.minusSeconds(10)
        val oldestTelemetryTimestamp = initialTimestamp.minusSeconds(60)

        val telemetryDatas = listOf(
            Telemetry(
                streamId = streamId,
                timestamp = oldestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = oldestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.2f,
                                    vestConfidence = 0.8f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(50),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(50),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.7f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(40),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(40),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.1f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(30),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(30),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.3f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(20),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(20),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.1f,
                                    vestConfidence = 0.2f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = newestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = newestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.9f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            PPEReportingEventTestResult(
                eventType = EventType.MISSING_HARD_HAT,
                cumulatedTimeOccurredSeconds = 50,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = PPEReportingEventTestSource(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = createTestPPEDetectionSettings(enumSetOf(PPETrackedItem.HARD_HAT)),
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsMissingVestForPPEHatNotTracked(): Named<PPEReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = AnalyticsEventingSettingsDTO(
            delayTimeSeconds = 5,
            alarmingSettings = AlarmingAnalyticsSettingsDTO(
                isEnabled = true,
                nextEventCooldownSeconds = 5
            ),
            reportingSettings = ReportingAnalyticsSettingsDTO(
                isEnabled = true,
                analysedTimeFrameSeconds = 60,
                analysisIntervalSeconds = 4,
                cumulativeEventOccurrenceTime = BigDecimal("0.45")
            )
        )
        val initialTimestamp = OffsetDateTime.now()
        val newestTelemetryTimestamp = initialTimestamp.minusSeconds(10)
        val oldestTelemetryTimestamp = initialTimestamp.minusSeconds(60)
        val telemetryDatas = listOf(
            Telemetry(
                streamId = streamId,
                timestamp = oldestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = oldestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.2f,
                                    vestConfidence = 0.8f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(50),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(50),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.7f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(40),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(40),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.1f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(30),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(30),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.3f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(20),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(20),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.1f,
                                    vestConfidence = 0.2f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = newestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = newestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.3f,
                                    vestConfidence = 0.9f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            PPEReportingEventTestResult(
                eventType = EventType.MISSING_VEST,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = PPEReportingEventTestSource(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = createTestPPEDetectionSettings(enumSetOf(PPETrackedItem.VEST)),
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsMissingVestForPPE(): Named<PPEReportingEventTestSource> {
        val streamId = UUID.randomUUID().toString()
        val analyticsEventingSettingsDTO = AnalyticsEventingSettingsDTO(
            delayTimeSeconds = 5,
            alarmingSettings = AlarmingAnalyticsSettingsDTO(
                isEnabled = true,
                nextEventCooldownSeconds = 5
            ),
            reportingSettings = ReportingAnalyticsSettingsDTO(
                isEnabled = true,
                analysedTimeFrameSeconds = 60,
                analysisIntervalSeconds = 4,
                cumulativeEventOccurrenceTime = BigDecimal("0.45")
            )
        )
        val initialTimestamp = OffsetDateTime.now()
        val newestTelemetryTimestamp = initialTimestamp.minusSeconds(10)
        val oldestTelemetryTimestamp = initialTimestamp.minusSeconds(60)
        val telemetryDatas = listOf(
            Telemetry(
                streamId = streamId,
                timestamp = oldestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = oldestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.7f,
                                    vestConfidence = 0.2f,
                                    personConfidence = 0.1f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(50),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(50),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.2f,
                                    vestConfidence = 0.3f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(40),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(40),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.8f,
                                    vestConfidence = 0.4f,
                                    personConfidence = 0.9f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(30),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(30),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.4f,
                                    vestConfidence = 0.1f,
                                    personConfidence = 0.8f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = initialTimestamp.minusSeconds(20),
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = initialTimestamp.minusSeconds(20),
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.9f,
                                    vestConfidence = 0.2f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            ),
            Telemetry(
                streamId = streamId,
                timestamp = newestTelemetryTimestamp,
                telemetryData = TelemetryProvider.generateTelemetryDTO(
                    timestamp = newestTelemetryTimestamp,
                    streamId = streamId,
                    instruction = TelemetryProvider.TelemetryInstruction(
                        ppe = TelemetryProvider.PPEInstruction(
                            enabled = true,
                            people = listOf(
                                TelemetryProvider.PPEPersonInstruction(
                                    hatConfidence = 0.8f,
                                    vestConfidence = 0.9f,
                                    personConfidence = 0.7f
                                )
                            )
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            PPEReportingEventTestResult(
                eventType = EventType.MISSING_VEST,
                cumulatedTimeOccurredSeconds = 40,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = PPEReportingEventTestSource(
            streamId = streamId,
            eventingSettings = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = createTestPPEDetectionSettings(),
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    data class PPEReportingEventTestSource(
        val streamId: String,
        val eventingSettings: AnalyticsEventingSettingsDTO,
        val analyticsDetectionSettingsCache: PPEAnalyticsAnalyticsDetectionSettingsCache,
        val telemetryEntities: List<Telemetry>,
        val expectedEventsSent: List<PPEReportingEventTestResult>,
        val shouldCancel: Boolean = false
    )

    data class PPEReportingEventTestResult(
        val streamId: String,
        val eventType: EventType,
        val cumulatedTimeOccurredSeconds: Int,
        val analysedTimeFrameEnd: OffsetDateTime,
        val analysedTimeFrameStart: OffsetDateTime
    )
}
