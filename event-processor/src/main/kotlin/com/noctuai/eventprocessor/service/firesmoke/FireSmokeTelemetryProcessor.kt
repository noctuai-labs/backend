package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.toFireSmokeTelemetryOrNull
import com.noctuai.eventprocessor.model.firesmoke.toPlainAnalyticsType
import com.noctuai.eventprocessor.service.TelemetryProcessor
import org.springframework.stereotype.Service

@Service
class FireSmokeTelemetryProcessor(
    private val fireSmokeEventService: FireSmokeAlarmingEventService,
    private val fireSmokeMetadataService: FireSmokeMetadataService,
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> =
        enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        val fireSmokeTelemetry = telemetryPayload.toFireSmokeTelemetryOrNull() ?: return
        val eventingSettings = analyticsEventingSettingsCacheService.getEventingSettings(
            fireSmokeTelemetry.streamId,
            fireSmokeTelemetry.analyticsType.toPlainAnalyticsType()
        )
        fireSmokeMetadataService.updateAnalyticsMetadata(fireSmokeTelemetry, eventingSettings)
        if (eventingSettings.alarmingSettings.isEnabled) {
            fireSmokeEventService.coordinateEvents(fireSmokeTelemetry, eventingSettings)
        }
    }
}
