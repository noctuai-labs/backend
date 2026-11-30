package com.noctuai.eventprocessor.service.ppe

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import com.noctuai.eventprocessor.service.TelemetryProcessor
import org.springframework.stereotype.Service

@Service
class PPETelemetryProcessor(
    private val ppeEventService: PPEAlarmingEventService,
    private val ppeMetadataService: PPEMetadataService,
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.PPE)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        telemetryPayload.analytics.ppe?.value?.let { ppeTelemetryValue ->
            val eventingSettings =
                analyticsEventingSettingsCacheService.getEventingSettings(telemetryPayload.streamId, AnalyticsType.PPE)
            val ppeTelemetry = PPETelemetry(
                streamId = telemetryPayload.streamId,
                people = ppeTelemetryValue.people,
                timestamp = telemetryPayload.timestamp
            )
            ppeMetadataService.updateMetadata(ppeTelemetry = ppeTelemetry, eventingSettings = eventingSettings)
            if (eventingSettings.alarmingSettings.isEnabled) {
                ppeEventService.processPPETelemetry(ppeTelemetry = ppeTelemetry, eventingSettings = eventingSettings)
            }
        }
    }
}
