package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.service.TelemetryProcessor
import org.springframework.stereotype.Service

@Service
class FlareInspectionTelemetryProcessor(
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService,
    private val flareInspectionAlarmingEventService: FlareInspectionAlarmingEventService,
    private val flareInspectionMetadataService: FlareInspectionMetadataService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FlareInspection)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        telemetryPayload.analytics.flareInspection?.value?.let { flareInspectionTelemetryValue ->
            val eventingSettings = analyticsEventingSettingsCacheService.getEventingSettings(
                streamId = telemetryPayload.streamId,
                analyticsType = AnalyticsType.FlareInspection
            )
            val flareInspectionTelemetry = FlareInspectionTelemetry(
                streamId = telemetryPayload.streamId,
                timestamp = telemetryPayload.timestamp,
                monitoringZones = flareInspectionTelemetryValue.monitoringZones
            )
            flareInspectionMetadataService.updateAnalyticsMetadata(flareInspectionTelemetry, eventingSettings)
            if (eventingSettings.alarmingSettings.isEnabled) {
                flareInspectionAlarmingEventService.coordinateEvents(flareInspectionTelemetry, eventingSettings)
            }
        }
    }
}
