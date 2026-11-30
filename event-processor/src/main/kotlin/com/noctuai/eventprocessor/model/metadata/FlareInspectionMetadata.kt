package com.noctuai.eventprocessor.model.metadata

private typealias ZoneId = String

data class FlareInspectionMetadata(
    val numberOfZonesForCurrentFrame: Int,
    val monitoringZoneStates: Map<ZoneId, FlareInspectionFireSmokeStates>
) : StreamAnalyticsMetadata {
    companion object {
        val Empty = FlareInspectionMetadata(numberOfZonesForCurrentFrame = 0, monitoringZoneStates = emptyMap())
    }
}

data class FlareInspectionFireSmokeStates(
    val fire: DeadTimeEventState,
    val smoke: DeadTimeEventState
)
