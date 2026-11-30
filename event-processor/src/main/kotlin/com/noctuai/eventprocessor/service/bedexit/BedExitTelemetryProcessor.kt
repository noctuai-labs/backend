package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.bedexit.BedExitTelemetry
import com.noctuai.eventprocessor.service.TelemetryProcessor
import com.noctuai.eventprocessor.service.bedexit.detection.OccupiedBedDetectionService
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitAlarmingEventSmoothingService
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitTelemetrySmoothingService
import org.springframework.stereotype.Service

@Service
class BedExitTelemetryProcessor(
    private val bedExitTelemetrySmoothingService: BedExitTelemetrySmoothingService,
    private val bedExitEventSmoothingService: BedExitAlarmingEventSmoothingService,
    private val occupiedBedDetectionService: OccupiedBedDetectionService,
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService
) : TelemetryProcessor {
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.BedExit)

    override suspend fun processTelemetry(telemetryPayload: TelemetryDTO) {
        val bedExitTelemetryAnalyticsDTO = telemetryPayload.analytics.bedExit
        if (bedExitTelemetryAnalyticsDTO != null && isBedExitAlarmingEnabled(telemetryPayload.streamId)) {
            val analysisResult =
                occupiedBedDetectionService.performTelemetryAnalysis(bedExitTelemetryAnalyticsDTO.value)
            val bedExitTelemetry = BedExitTelemetry(
                streamId = telemetryPayload.streamId,
                bedsState = analysisResult,
                telemetryData = telemetryPayload
            )
            val smoothedTelemetry = bedExitTelemetrySmoothingService.smoothOutBedTelemetry(bedExitTelemetry)
            bedExitEventSmoothingService.coordinateBedExitEvents(smoothedTelemetry)
        }
    }

    private fun isBedExitAlarmingEnabled(streamId: String) =
        analyticsEventingSettingsCacheService.getEventingSettings(
            streamId,
            AnalyticsType.BedExit
        ).alarmingSettings.isEnabled
}
