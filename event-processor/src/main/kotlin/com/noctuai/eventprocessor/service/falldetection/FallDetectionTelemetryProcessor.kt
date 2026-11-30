package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.extensions.toFallDetectionTelemetryOrNull
import com.noctuai.eventprocessor.service.TelemetryProcessor
import org.springframework.stereotype.Service

@Service
class FallDetectionTelemetryProcessor(
    private val fallDetectionEventService: FallDetectionAlarmingEventService,
    private val fallDetectionSmoothingService: FallDetectionSmoothingService,
    private val fallDetectionMetadataService: FallDetectionMetadataService,
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FallDetection)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        val fallDetectionTelemetry = telemetryPayload.toFallDetectionTelemetryOrNull() ?: return
        val smoothingResult = fallDetectionSmoothingService.processTelemetry(fallDetectionTelemetry)
        val analyticsEventingSettings = analyticsEventingSettingsCacheService.getEventingSettings(
            telemetryPayload.streamId,
            AnalyticsType.FallDetection
        )
        if (analyticsEventingSettings.alarmingSettings.isEnabled) {
            fallDetectionEventService.coordinateEvents(
                telemetry = fallDetectionTelemetry,
                smoothingResult = smoothingResult,
                eventingSettings = analyticsEventingSettings
            )
        }
        fallDetectionMetadataService.notifyAboutTelemetryUpdate(
            streamId = telemetryPayload.streamId,
            fallDetectionSmoothingResult = smoothingResult,
            numberOfPeopleOnFrame = fallDetectionTelemetry.detectedPeople.size,
            eventingSettings = analyticsEventingSettings
        )
    }
}
