package com.noctuai.eventprocessor.service

import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitValueDTO
import com.noctuai.eventprocessor.config.BedExitAlgorithmThresholds
import com.noctuai.eventprocessor.config.BodyInBedFactor
import com.noctuai.eventprocessor.extensions.area
import com.noctuai.eventprocessor.extensions.bottomCenter
import com.noctuai.eventprocessor.extensions.contains
import com.noctuai.eventprocessor.extensions.overlappingArea
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.service.bedexit.detection.OccupiedBedDetectionService
import com.noctuai.eventprocessor.sources.OccupiedBedDetectionServiceTestSources
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle

private const val BODY_IN_BED_FACTOR_STANDARD = 0.7f
private const val BODY_IN_BED_FACTOR_BOTTOM_CENTER_IN_BED = 0.2f

@TestInstance(Lifecycle.PER_CLASS)
class OccupiedBedDetectionServiceTest {

    private val tested = OccupiedBedDetectionService(
        BedExitAlgorithmThresholds(
            bodyInBedFactor = BodyInBedFactor(
                standard = BODY_IN_BED_FACTOR_STANDARD,
                bottomCenterInBed = BODY_IN_BED_FACTOR_BOTTOM_CENTER_IN_BED
            )
        )
    )

    @Test
    fun `should return analysis with no occupied beds when no heads or bodies overlap beds`() {
        // Given
        val bedExitTelemetry = OccupiedBedDetectionServiceTestSources.getTelemetryOfNonOverlappingData()
        val expectedResult = TelemetryBedsState(occupiedBedsCount = 0, unoccupiedBedsCount = bedExitTelemetry.beds.size)

        // When
        val result = tested.performTelemetryAnalysis(bedExitTelemetry)

        // Then
        assertThat(result).isEqualTo(expectedResult)
    }

    @Test
    fun `should mark beds as occupied if they have any intersection with floating heads given telemetry with no bodies`() {
        // Given
        val floatingHeadsTelemetry = OccupiedBedDetectionServiceTestSources.getSampleBedExitTelemetry()
            .copy(people = emptyList())
        val expectedAnalysis = getExpectedFloatingHeadTelemetryAnalysis(floatingHeadsTelemetry)

        // When
        val result = tested.performTelemetryAnalysis(floatingHeadsTelemetry)

        // Then
        assertThat(result).isEqualTo(expectedAnalysis)
    }

    @Test
    fun `should mark beds as occupied if they have overlapping area with person above threshold given telemetry with no heads`() {
        // Given
        val peopleTelemetry = OccupiedBedDetectionServiceTestSources.getSampleBedExitTelemetry()
            .copy(heads = emptyList())
        val expectedAnalysis = getExpectedPeopleOnlyTelemetryAnalysis(peopleTelemetry)

        // When
        val result = tested.performTelemetryAnalysis(peopleTelemetry)

        // Then
        assertThat(expectedAnalysis).isEqualTo(result)
    }

    @Test
    fun `should not mark bed as occupied if bottom center of person's bbox is within bed's bbox but threshold is not exceeded`() {
        // Given
        val sampleTelemetry = OccupiedBedDetectionServiceTestSources.getSampleBedExitTelemetry()
        val matchingTelemetries = sampleTelemetry.beds.asSequence()
            .flatMap { bed ->
                sampleTelemetry.people.asSequence().map { person -> person to bed }
            }.filter { (person, bed) ->
                person.bbox.bottomCenter in bed.bbox &&
                    person.bbox.overlappingArea(bed.bbox) / person.bbox.area < BODY_IN_BED_FACTOR_BOTTOM_CENTER_IN_BED
            }.map { (person, bed) ->
                TelemetryBedExitValueDTO(beds = listOf(bed), people = listOf(person), heads = emptyList())
            }.toList()
            .also { assertThat(it).isNotEmpty() }
        val expectedBedExitAnalysis = TelemetryBedsState(occupiedBedsCount = 0, unoccupiedBedsCount = 1)

        matchingTelemetries.forEach { telemetry ->
            // When
            val result = tested.performTelemetryAnalysis(telemetry)

            // Then
            assertThat(result).isEqualTo(expectedBedExitAnalysis)
        }
    }

    @Disabled
    @Test
    fun `should return proper analysis data for input telemetry`() {
        // Given
        val bedExitTelemetry = OccupiedBedDetectionServiceTestSources.getSampleBedExitTelemetry()

        // When
        val result = tested.performTelemetryAnalysis(bedExitTelemetry)

        // Then
        // TODO enable and amend proper tests once data with expected results is given
    }

    private fun getExpectedFloatingHeadTelemetryAnalysis(floatingHeadsTelemetry: TelemetryBedExitValueDTO): TelemetryBedsState {
        val remainingNonMatchedHeads = floatingHeadsTelemetry.heads.toMutableList()
        val (occupiedBeds, unoccupiedBeds) = floatingHeadsTelemetry.beds
            .partition { bed ->
                remainingNonMatchedHeads
                    .find { it.bbox.overlappingArea(bed.bbox) > 0 }
                    ?.also { remainingNonMatchedHeads.remove(it) }
                    .let { it != null }
            }
        return TelemetryBedsState(occupiedBedsCount = occupiedBeds.size, unoccupiedBedsCount = unoccupiedBeds.size)
    }

    private fun getExpectedPeopleOnlyTelemetryAnalysis(peopleTelemetry: TelemetryBedExitValueDTO): TelemetryBedsState {
        val remainingNonMatchedPeople = peopleTelemetry.people.toMutableList()
        val (occupiedBeds, unoccupiedBeds) = peopleTelemetry.beds
            .partition { bed ->
                remainingNonMatchedPeople
                    .find { person ->
                        val minOverlapFactor = when (person.bbox.bottomCenter) {
                            in bed.bbox -> BODY_IN_BED_FACTOR_BOTTOM_CENTER_IN_BED
                            else -> BODY_IN_BED_FACTOR_STANDARD
                        }
                        person.bbox.overlappingArea(bed.bbox) / person.bbox.area >= minOverlapFactor
                    }?.also { remainingNonMatchedPeople.remove(it) }
                    .let { it != null }
            }
        return TelemetryBedsState(occupiedBedsCount = occupiedBeds.size, unoccupiedBedsCount = unoccupiedBeds.size)
    }
}
