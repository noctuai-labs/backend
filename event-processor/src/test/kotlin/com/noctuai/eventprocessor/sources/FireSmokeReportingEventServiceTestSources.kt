package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AlarmingAnalyticsSettingsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.EventType
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import com.noctuai.persistence.generators.TelemetryProvider
import com.noctuai.persistence.model.analytics.Telemetry
import org.junit.jupiter.api.Named
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID

object FireSmokeReportingEventServiceTestSources {

    fun fireTunnelReportingTestSource() = listOf(
        eventSentAfter60secondsForFireTunnel(),
        eventSentAfter60secondsForFireAndSmokeTunnel(),
        eventSentAfter60secondsForFire(),
        eventSentAfter60secondsForFireAndSmoke()
    )

    private fun eventSentAfter60secondsForFireTunnel(): Named<FireSmokeReportingEventTestSource> {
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
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.9f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.6f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.1f,
                            smokeConfidence = 0.3f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.1f,
                            smokeConfidence = 0.1f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            FireSmokeReportingEventTestResult(
                eventType = EventType.FIRE_TUNNEL,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = FireSmokeReportingEventTestSource(
            streamId = streamId,
            analyticsEventingSettingsDTO = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent,
            analyticsType = AnalyticsType.FireSmokeTunnel
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsForFireAndSmokeTunnel(): Named<FireSmokeReportingEventTestSource> {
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
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.3f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.4f,
                            smokeConfidence = 0.6f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.2f,
                            smokeConfidence = 0.6f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.6f,
                            smokeConfidence = 0.9f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.7f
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
                        fireSmokeTunnel = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            FireSmokeReportingEventTestResult(
                eventType = EventType.FIRE_TUNNEL,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            ),
            FireSmokeReportingEventTestResult(
                eventType = EventType.SMOKE_TUNNEL,
                cumulatedTimeOccurredSeconds = 40,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = FireSmokeReportingEventTestSource(
            streamId = streamId,
            analyticsEventingSettingsDTO = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent,
            analyticsType = AnalyticsType.FireSmokeTunnel
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsForFire(): Named<FireSmokeReportingEventTestSource> {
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
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.9f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.6f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.1f,
                            smokeConfidence = 0.3f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.1f,
                            smokeConfidence = 0.1f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            FireSmokeReportingEventTestResult(
                eventType = EventType.FIRE,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = FireSmokeReportingEventTestSource(
            streamId = streamId,
            analyticsEventingSettingsDTO = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent,
            analyticsType = AnalyticsType.FireSmoke
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    private fun eventSentAfter60secondsForFireAndSmoke(): Named<FireSmokeReportingEventTestSource> {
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
        val analyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.3f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.4f,
                            smokeConfidence = 0.6f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.2f,
                            smokeConfidence = 0.6f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.6f,
                            smokeConfidence = 0.9f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.7f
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
                        fireSmoke = TelemetryProvider.FireInstruction(
                            enabled = true,
                            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
                            smokeStatus = TelemetryFireSmokeStatus.DETECTED,
                            fireConfidence = 0.9f,
                            smokeConfidence = 0.2f
                        )
                    )
                )
            )
        )
        val expectedEventsSent = listOf(
            FireSmokeReportingEventTestResult(
                eventType = EventType.FIRE,
                cumulatedTimeOccurredSeconds = 30,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            ),
            FireSmokeReportingEventTestResult(
                eventType = EventType.SMOKE,
                cumulatedTimeOccurredSeconds = 40,
                streamId = streamId,
                analysedTimeFrameStart = oldestTelemetryTimestamp,
                analysedTimeFrameEnd = newestTelemetryTimestamp
            )
        )
        val source = FireSmokeReportingEventTestSource(
            streamId = streamId,
            analyticsEventingSettingsDTO = analyticsEventingSettingsDTO,
            analyticsDetectionSettingsCache = analyticsDetectionSettingsCache,
            telemetryEntities = telemetryDatas,
            expectedEventsSent = expectedEventsSent,
            analyticsType = AnalyticsType.FireSmoke
        )
        return Named.named(
            "For time frame of ${analyticsEventingSettingsDTO.reportingSettings.analysedTimeFrameSeconds}" + " events were sent: $expectedEventsSent",
            source
        )
    }

    data class FireSmokeReportingEventTestSource(
        val streamId: String,
        val analyticsEventingSettingsDTO: AnalyticsEventingSettingsDTO,
        val analyticsDetectionSettingsCache: FireBasedAnalyticsDetectionSettingsCache,
        val telemetryEntities: List<Telemetry>,
        val expectedEventsSent: List<FireSmokeReportingEventTestResult>,
        val analyticsType: AnalyticsType,
        val shouldCancel: Boolean = false
    )

    data class FireSmokeReportingEventTestResult(
        val streamId: String,
        val eventType: EventType,
        val cumulatedTimeOccurredSeconds: Int,
        val analysedTimeFrameStart: OffsetDateTime,
        val analysedTimeFrameEnd: OffsetDateTime
    )
}
