package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.service.TelemetryProcessor
import org.springframework.stereotype.Service

@Service
class IntruderDetectionTelemetryProcessor(
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService,
    private val intruderDetectionAlarmingEventService: IntruderDetectionAlarmingEventService,
    private val intruderDetectionSmoothingService: IntruderDetectionSmoothingService,
    private val intruderDetectionMetadataService: IntruderDetectionMetadataService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.IntruderDetection)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        val intruderDetectionTelemetry = telemetryPayload.toIntruderDetectionTelemetryOrNull() ?: return
        val eventingSettings = analyticsEventingSettingsCacheService.getEventingSettings(
            streamId = telemetryPayload.streamId,
            analyticsType = AnalyticsType.IntruderDetection
        )
        val smoothingResult = intruderDetectionSmoothingService.processTelemetry(intruderDetectionTelemetry)
        intruderDetectionMetadataService.updateAnalyticsMetadata(
            telemetry = intruderDetectionTelemetry,
            smoothingResult = smoothingResult,
            eventingSettings = eventingSettings
        )
        if (eventingSettings.alarmingSettings.isEnabled) {
            intruderDetectionAlarmingEventService.processTelemetry(
                telemetry = intruderDetectionTelemetry,
                smoothingResult = smoothingResult,
                eventingSettings = eventingSettings
            )
        }
    }

    private fun TelemetryDTO.toIntruderDetectionTelemetryOrNull() = analytics.intruderDetection?.value?.let {
        IntruderDetectionTelemetry(
            streamId = streamId,
            timestamp = timestamp,
            intruders = it.intruders,
            numberOfPeopleOnFrame = it.intruders.size + it.others.size
        )
    }
}
