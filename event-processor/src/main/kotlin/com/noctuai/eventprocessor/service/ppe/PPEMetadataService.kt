package com.noctuai.eventprocessor.service.ppe

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.PPEMetadata
import com.noctuai.eventprocessor.model.metadata.getNewState
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import com.noctuai.eventprocessor.service.AnalyticsMetadataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class PPEMetadataService : AnalyticsMetadataService<PPEMetadata> {
    private val logger = KotlinLogging.logger { }

    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.PPE)
    private val currentStreamsAnalyticsPersonMetadata = ConcurrentHashMap<String, PPEPeopleMetadataForStream>()

    override fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): PPEMetadata =
        currentStreamsAnalyticsPersonMetadata[streamId]?.toPPEMetadata()
            ?: throw MetadataNotFoundException(streamId, analyticsType)

    override fun removeStreamAnalyticsMetadata(streamId: String) {
        currentStreamsAnalyticsPersonMetadata.remove(streamId)
        logger.info { "Removed PPE metadata for stream with ID $streamId" }
    }

    fun updateMetadata(ppeTelemetry: PPETelemetry, eventingSettings: AnalyticsEventingSettingsDTO) {
        val currentlyTrackedPeople = currentStreamsAnalyticsPersonMetadata
            .getOrPut(ppeTelemetry.streamId) { PPEPeopleMetadataForStream() }
            .ppeTrackedPeople

        val deadTimeSeconds = eventingSettings.delayTimeSeconds.toLong()
        ppeTelemetry.people.forEach { telemetryPersonDTO ->
            val personStateToUpdate = currentlyTrackedPeople[telemetryPersonDTO.id]
            val newHatState = personStateToUpdate.getItemEventState(PPETrackedItem.HARD_HAT)
                .getNewState(
                    isEventDetected = telemetryPersonDTO.hardHat.status == TelemetryPPEStatus.NOT_DETECTED,
                    newEventTimestamp = ppeTelemetry.timestamp,
                    deadTimeSeconds = deadTimeSeconds
                )
            val newVestState = personStateToUpdate.getItemEventState(PPETrackedItem.VEST)
                .getNewState(
                    isEventDetected = telemetryPersonDTO.vest.status == TelemetryPPEStatus.NOT_DETECTED,
                    newEventTimestamp = ppeTelemetry.timestamp,
                    deadTimeSeconds = deadTimeSeconds
                )
            val updatedPersonState = PPEPersonMetadata(
                ppeItemsStatesMap = mapOf(
                    PPETrackedItem.HARD_HAT to newHatState,
                    PPETrackedItem.VEST to newVestState
                )
            )
            currentlyTrackedPeople[telemetryPersonDTO.id] = updatedPersonState
        }
        val receivedPersonIdsFromTelemetry = ppeTelemetry.people.mapTo(HashSet()) { it.id }
        currentlyTrackedPeople.keys.retainAll(receivedPersonIdsFromTelemetry)
    }

    private data class PPEPeopleMetadataForStream(
        val ppeTrackedPeople: ConcurrentHashMap<Long, PPEPersonMetadata> = ConcurrentHashMap()
    )

    private data class PPEPersonMetadata(
        val ppeItemsStatesMap: Map<PPETrackedItem, DeadTimeEventState>
    )

    private fun PPEPersonMetadata?.getItemEventState(itemType: PPETrackedItem) =
        this?.ppeItemsStatesMap?.get(itemType) ?: DeadTimeEventState.Inactive

    private fun PPEPeopleMetadataForStream.toPPEMetadata() = PPEMetadata(
        numberOfPeopleOnFrame = ppeTrackedPeople.size,
        numberOfMissingHelmets = ppeTrackedPeople.count { it.value.isItemDetected(PPETrackedItem.HARD_HAT) },
        numberOfMissingVests = ppeTrackedPeople.count { it.value.isItemDetected(PPETrackedItem.VEST) }
    )

    private fun PPEPersonMetadata.isItemDetected(itemType: PPETrackedItem) =
        ppeItemsStatesMap[itemType] == DeadTimeEventState.Active
}
