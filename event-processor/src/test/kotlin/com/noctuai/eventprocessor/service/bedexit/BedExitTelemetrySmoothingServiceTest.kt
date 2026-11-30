package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.eventprocessor.collection.prepareSampleBedExitTelemetry
import com.noctuai.eventprocessor.config.BedExitSmoothingConfig
import com.noctuai.eventprocessor.model.bedexit.TelemetryBedsState
import com.noctuai.eventprocessor.service.bedexit.smoothing.BedExitTelemetrySmoothingService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

class BedExitTelemetrySmoothingServiceTest {

    private val bedExitSmoothingConfig = BedExitSmoothingConfig(threshold = 0.5, windowSize = 15)
    private val tested = BedExitTelemetrySmoothingService(bedExitSmoothingConfig)

    @Test
    fun `should correctly smooth out telemetry for first tick`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val incomingTelemetry = prepareSampleBedExitTelemetry(streamId = streamId, occupied = 5, unoccupied = 5)

        // When
        val result = tested.smoothOutBedTelemetry(incomingTelemetry)

        // Then
        assertEquals(result.bedsState, TelemetryBedsState(5, 5))
    }

    @Test
    fun `should correctly smooth out telemetry for sixteenth tick with two states with same occurrence count`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val incomingTelemetry = prepareSampleBedExitTelemetry(streamId = streamId, occupied = 5, unoccupied = 5)
        val previousTelemetries =
            List(4) { prepareSampleBedExitTelemetry(streamId = streamId, occupied = 5, unoccupied = 5) } +
                List(5) { prepareSampleBedExitTelemetry(streamId = streamId, occupied = 6, unoccupied = 4) } +
                List(4) { prepareSampleBedExitTelemetry(streamId = streamId, occupied = 6, unoccupied = 3) }

        // When
        previousTelemetries.forEach {
            tested.smoothOutBedTelemetry(it)
        }
        val result = tested.smoothOutBedTelemetry(incomingTelemetry)

        // Then
        assertEquals(result.bedsState, TelemetryBedsState(5, 5))
    }

    @Test
    fun `should process telemetries for different streams separately calculating result per stream`() {
        // Given
        val streamIds = List(10) { UUID.randomUUID().toString() }
        val fixedBedStatesPerStream = streamIds.associateWith {
            TelemetryBedsState(
                occupiedBedsCount = Random.nextInt(0, 100),
                unoccupiedBedsCount = Random.nextInt(0, 100)
            )
        }
        val initialTimestamp = OffsetDateTime.now()
        val allTelemetriesShuffledBetweenStreams = streamIds.flatMap { streamId ->
            val fixedBedState = fixedBedStatesPerStream[streamId]!!
            List(Random.nextInt(10, 20)) {
                prepareSampleBedExitTelemetry(
                    streamId = streamId,
                    occupied = fixedBedState.occupiedBedsCount,
                    unoccupied = fixedBedState.unoccupiedBedsCount,
                    telemetryTimestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
        }.shuffled().sortedBy { it.telemetryData.timestamp }

        // When
        val resultsPerStream = allTelemetriesShuffledBetweenStreams
            .map { tested.smoothOutBedTelemetry(it) }
            .groupBy { it.streamId }

        // Then
        resultsPerStream.forEach { (streamId, results) ->
            val singleResultBedState = results.map { it.bedsState }.toSet().single()
            assertEquals(fixedBedStatesPerStream[streamId]!!, singleResultBedState)
        }
    }
}
