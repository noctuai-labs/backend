package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionIntruderDTO
import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.IntruderDetectionMetadata
import com.noctuai.eventprocessor.service.intruderdetection.IntruderDetectionSmoothingResult
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

object IntruderDetectionMetadataServiceTestSources {

    fun intruderDetectionUpdateSource(): List<Named<IntruderDetectionMetadataSource>> = listOf(
        detectedButNotPassingDeadTime(),
        detectedAndPassingDeadTime(),
        detectedButCancelled(),
        notDetected()
    )

    private fun detectedButNotPassingDeadTime(): Named<IntruderDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(3..8)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = delayTimeSeconds)
        val detectionThreshold = Random.nextFloat()
        val telemetries = createIntruderDetectionTelemetryInputs(
            count = delayTimeSeconds - 1,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { true }
        )
        val source = IntruderDetectionMetadataSource(
            streamId = streamId,
            eventingSettings = eventingSettings,
            incomingTelemetries = telemetries,
            expectedMetadataAfterProcessing = IntruderDetectionMetadata(
                eventState = DeadTimeEventState.WithinDeadTime(telemetries.first().telemetry.timestamp),
                detectionConfidence = telemetries.last().smoothedConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetries.last().telemetry.numberOfPeopleOnFrame
            )
        )
        return named(
            "Intrusion detected ${telemetries.size} times, " +
                "but not passing deadTime of ${eventingSettings.delayTimeSeconds} seconds",
            source
        )
    }

    private fun detectedAndPassingDeadTime(): Named<IntruderDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(3..8)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = delayTimeSeconds)
        val detectionThreshold = Random.nextFloat()
        val telemetries = createIntruderDetectionTelemetryInputs(
            count = delayTimeSeconds + 1,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { true }
        )
        val source = IntruderDetectionMetadataSource(
            streamId = streamId,
            eventingSettings = eventingSettings,
            incomingTelemetries = telemetries,
            expectedMetadataAfterProcessing = IntruderDetectionMetadata(
                eventState = DeadTimeEventState.Active,
                detectionConfidence = telemetries.last().smoothedConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetries.last().telemetry.numberOfPeopleOnFrame
            )
        )
        return named(
            "Intrusion detected ${telemetries.size} times, " +
                "passing deadTime of ${eventingSettings.delayTimeSeconds} seconds",
            source
        )
    }

    private fun detectedButCancelled(): Named<IntruderDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(3..8)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = delayTimeSeconds)
        val detectionThreshold = Random.nextFloat()
        val telemetries = createIntruderDetectionTelemetryInputs(
            count = delayTimeSeconds,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { it != delayTimeSeconds - 1 }
        )
        val source = IntruderDetectionMetadataSource(
            streamId = streamId,
            eventingSettings = eventingSettings,
            incomingTelemetries = telemetries,
            expectedMetadataAfterProcessing = IntruderDetectionMetadata(
                eventState = DeadTimeEventState.Inactive,
                detectionConfidence = telemetries.last().smoothedConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetries.last().telemetry.numberOfPeopleOnFrame
            )
        )
        return named(
            "Intrusion detected ${telemetries.size - 1} times, " +
                "but not detected in last telemetry",
            source
        )
    }

    private fun notDetected(): Named<IntruderDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(3..8)
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = delayTimeSeconds)
        val detectionThreshold = Random.nextFloat()
        val telemetries = createIntruderDetectionTelemetryInputs(
            count = delayTimeSeconds,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { false }
        )
        val source = IntruderDetectionMetadataSource(
            streamId = streamId,
            eventingSettings = eventingSettings,
            incomingTelemetries = telemetries,
            expectedMetadataAfterProcessing = IntruderDetectionMetadata(
                eventState = DeadTimeEventState.Inactive,
                detectionConfidence = telemetries.last().smoothedConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetries.last().telemetry.numberOfPeopleOnFrame
            )
        )
        return named("Intrusion not detected", source)
    }

    private inline fun createIntruderDetectionTelemetryInputs(
        count: Int,
        streamId: String,
        detectionThreshold: Float,
        instructionDetectedMapping: (telemetryIndex: Int) -> Boolean
    ): List<IntruderDetectionSingleTelemetryInput> {
        val initialTelemetryTimestamp = OffsetDateTime.now()
        return List(count) {
            IntruderDetectionSingleTelemetryInput(
                telemetry = IntruderDetectionTelemetry(
                    streamId = streamId,
                    timestamp = initialTelemetryTimestamp + it.seconds,
                    intruders = List(Random.nextInt(1..5)) {
                        TelemetryIntruderDetectionIntruderDTO(
                            Random.nextFloat(),
                            createRandomBoundingBox()
                        )
                    },
                    numberOfPeopleOnFrame = Random.nextInt(5..10)
                ),
                smoothingResult = IntruderDetectionSmoothingResult(
                    detectionConfidence = when (instructionDetectedMapping(it)) {
                        true -> randomFloat(detectionThreshold, 1f)
                        false -> randomFloat(0f, detectionThreshold)
                    },
                    detectionThreshold = detectionThreshold
                )
            )
        }
    }

    private fun IntruderDetectionSingleTelemetryInput.smoothedConfidenceAsBigDecimal() =
        smoothingResult.detectionConfidence.toOutputBigDecimal()
}

data class IntruderDetectionMetadataSource(
    val streamId: String,
    val eventingSettings: AnalyticsEventingSettingsDTO,
    val incomingTelemetries: List<IntruderDetectionSingleTelemetryInput>,
    val expectedMetadataAfterProcessing: IntruderDetectionMetadata
)
