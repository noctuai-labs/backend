package com.noctuai.standalone.webapp.extensions

import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FallDetectionMetadata
import com.noctuai.eventprocessor.model.metadata.FireSmokeMetadata
import com.noctuai.eventprocessor.model.metadata.FlareInspectionMetadata
import com.noctuai.eventprocessor.model.metadata.IntruderDetectionMetadata
import com.noctuai.eventprocessor.model.metadata.PPEMetadata
import com.noctuai.eventprocessor.model.metadata.StreamAnalyticsMetadata
import com.noctuai.standalone.webapp.model.AnalyticsMetadataDTO
import com.noctuai.standalone.webapp.model.FallDetectionMetadataDTO
import com.noctuai.standalone.webapp.model.FireMetadataDTO
import com.noctuai.standalone.webapp.model.FlareInspectionMetadataDTO
import com.noctuai.standalone.webapp.model.IntruderDetectionMetadataDTO
import com.noctuai.standalone.webapp.model.PPEMetadataDTO

fun StreamAnalyticsMetadata.toResponseDTO(): AnalyticsMetadataDTO = when (this) {
    is FallDetectionMetadata -> toDTO()
    is FireSmokeMetadata -> toDTO()
    is PPEMetadata -> toDTO()
    is FlareInspectionMetadata -> toDTO()
    is IntruderDetectionMetadata -> toDTO()
}

private fun FireSmokeMetadata.toDTO() = FireMetadataDTO(
    isFireDetected = smoothedEventStates.fire == DeadTimeEventState.Active,
    fireConfidence = singleFrameConfidences.fireConfidence,
    isSmokeDetected = smoothedEventStates.smoke == DeadTimeEventState.Active,
    smokeConfidence = singleFrameConfidences.smokeConfidence
)

private fun FallDetectionMetadata.toDTO() = FallDetectionMetadataDTO(
    isFallDetected = eventState == DeadTimeEventState.Active,
    fallConfidence = fallConfidence,
    numberOfPeopleOnFrame = numberOfPeopleOnFrame
)

private fun PPEMetadata.toDTO() = PPEMetadataDTO(
    numberOfMissingHelmets = numberOfMissingHelmets,
    numberOfMissingVests = numberOfMissingVests,
    numberOfPeopleOnFrame = numberOfPeopleOnFrame
)

private fun FlareInspectionMetadata.toDTO() = FlareInspectionMetadataDTO(
    numberOfZones = numberOfZonesForCurrentFrame,
    numberOfZonesWithFire = monitoringZoneStates.values.count { it.fire == DeadTimeEventState.Active },
    numberOfZonesWithSmoke = monitoringZoneStates.values.count { it.smoke == DeadTimeEventState.Active }
)

private fun IntruderDetectionMetadata.toDTO() = IntruderDetectionMetadataDTO(
    isIntrusionDetected = eventState == DeadTimeEventState.Active,
    detectionConfidence = detectionConfidence,
    numberOfPeopleOnFrame = numberOfPeopleOnFrame
)
