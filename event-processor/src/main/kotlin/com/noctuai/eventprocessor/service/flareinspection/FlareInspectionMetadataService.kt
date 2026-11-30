package com.noctuai.eventprocessor.service.flareinspection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FlareInspectionFireSmokeStates
import com.noctuai.eventprocessor.model.metadata.FlareInspectionMetadata
import com.noctuai.eventprocessor.model.metadata.getNewState
import com.noctuai.eventprocessor.service.AnalyticsMetadataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap

@Service
class FlareInspectionMetadataService : AnalyticsMetadataService<FlareInspectionMetadata> {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FlareInspection)
    private val currentStreamMetadata = ConcurrentHashMap<String, FlareInspectionMetadata>()

    fun updateAnalyticsMetadata(telemetry: FlareInspectionTelemetry, eventingSettings: AnalyticsEventingSettingsDTO) {
        logger.debug { "Updating flare inspection metadata for streamId: ${telemetry.streamId}" }
        val currentZonesCount = telemetry.monitoringZones.size
        val oldMetadata = currentStreamMetadata[telemetry.streamId] ?: FlareInspectionMetadata.Empty
        val newZoneStates = getNewZoneStates(
            flareInspectionTelemetry = telemetry,
            oldMetadata = oldMetadata,
            eventingSettings = eventingSettings
        )
        currentStreamMetadata[telemetry.streamId] = FlareInspectionMetadata(
            numberOfZonesForCurrentFrame = currentZonesCount,
            monitoringZoneStates = newZoneStates
        )
    }

    override fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): FlareInspectionMetadata =
        currentStreamMetadata[streamId] ?: throw MetadataNotFoundException(streamId, analyticsType)

    override fun removeStreamAnalyticsMetadata(streamId: String) {
        currentStreamMetadata.remove(streamId)
    }

    private fun getNewZoneStates(
        flareInspectionTelemetry: FlareInspectionTelemetry,
        oldMetadata: FlareInspectionMetadata,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) = flareInspectionTelemetry.monitoringZones.entries.associate { (zoneId, value) ->
        val oldZoneData = oldMetadata.monitoringZoneStates[zoneId]
        zoneId to FlareInspectionFireSmokeStates(
            fire = getNewEventState(
                oldState = oldZoneData?.fire,
                currentFlareInspectionValue = value.fire,
                telemetryTimestamp = flareInspectionTelemetry.timestamp,
                eventingSettings = eventingSettings
            ),
            smoke = getNewEventState(
                oldState = oldZoneData?.smoke,
                currentFlareInspectionValue = value.smoke,
                telemetryTimestamp = flareInspectionTelemetry.timestamp,
                eventingSettings = eventingSettings
            )
        )
    }

    private fun getNewEventState(
        oldState: DeadTimeEventState?,
        currentFlareInspectionValue: TelemetryFlareInspectionFireSmokeValueDTO,
        telemetryTimestamp: OffsetDateTime,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) = oldState?.getNewState(
        isEventDetected = currentFlareInspectionValue.status == TelemetryFlareInspectionFireSmokeStatus.DETECTED,
        newEventTimestamp = telemetryTimestamp,
        deadTimeSeconds = eventingSettings.delayTimeSeconds.toLong()
    ) ?: when (currentFlareInspectionValue.status) {
        TelemetryFlareInspectionFireSmokeStatus.DETECTED -> DeadTimeEventState.WithinDeadTime(telemetryTimestamp)
        TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED -> DeadTimeEventState.Inactive
    }
}
