package com.noctuai.eventprocessor.service.bedexit.detection

import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitDetectionDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitValueDTO
import com.noctuai.eventprocessor.config.BedExitAlgorithmThresholds
import com.noctuai.eventprocessor.extensions.area
import com.noctuai.eventprocessor.extensions.bottomCenter
import com.noctuai.eventprocessor.extensions.contains
import com.noctuai.eventprocessor.extensions.overlappingArea
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import org.springframework.stereotype.Service

@Service
class OccupiedBedDetectionService(private val bedExitAlgorithmThresholds: BedExitAlgorithmThresholds) {

    fun performTelemetryAnalysis(bedExitTelemetry: TelemetryBedExitValueDTO): TelemetryBedsState {
        val remainingNonMatchedPeople = bedExitTelemetry.people.toMutableList()
        val remainingNonMatchedFloatingHeads = bedExitTelemetry.getNonMatchedFloatingHeads().toMutableList()

        val (occupiedBeds, unoccupiedBeds) = bedExitTelemetry.beds
            .partition { bed ->
                val personMatcher = {
                    remainingNonMatchedPeople
                        .find { person -> isBedOccupiedByPerson(bed = bed, person = person) }
                        ?.also { remainingNonMatchedPeople.remove(it) }
                        .let { it != null }
                }
                val floatingHeadMatcher = {
                    remainingNonMatchedFloatingHeads
                        .find { head -> head.bbox.overlappingArea(bed.bbox) > 0 }
                        ?.also { remainingNonMatchedFloatingHeads.remove(it) }
                        .let { it != null }
                }
                personMatcher() || floatingHeadMatcher()
            }
        return TelemetryBedsState(occupiedBedsCount = occupiedBeds.size, unoccupiedBedsCount = unoccupiedBeds.size)
    }

    private fun isBedOccupiedByPerson(
        bed: TelemetryBedExitDetectionDTO,
        person: TelemetryBedExitDetectionDTO
    ): Boolean {
        val minOverlapFactor = when (person.bbox.bottomCenter) {
            in bed.bbox -> bedExitAlgorithmThresholds.bodyInBedFactor.bottomCenterInBed
            else -> bedExitAlgorithmThresholds.bodyInBedFactor.standard
        }
        return person.bbox.overlappingArea(bed.bbox) / person.bbox.area >= minOverlapFactor
    }

    private fun TelemetryBedExitValueDTO.getNonMatchedFloatingHeads(): Sequence<TelemetryBedExitDetectionDTO> {
        val remainingPeopleToMatchHeads = people.toMutableList()
        return heads.asSequence()
            .filter { head ->
                remainingPeopleToMatchHeads
                    .find { person -> head.bbox in person.bbox }
                    ?.also { remainingPeopleToMatchHeads.remove(it) }
                    .let { it == null }
            }
    }
}
