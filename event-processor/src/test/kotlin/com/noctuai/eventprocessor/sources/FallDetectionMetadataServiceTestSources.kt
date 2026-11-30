package com.noctuai.eventprocessor.sources

import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FallDetectionMetadata
import com.noctuai.eventprocessor.service.falldetection.FallDetectionSmoothingResult
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

object FallDetectionMetadataServiceTestSources {

    fun fallDetectionUpdateSource() = listOf(
        detectedAndNotPassingDeadTime(),
        detectedAndPassingDeadTime(),
        detectedButCancelled(),
        notDetected()
    )

    private fun detectedAndNotPassingDeadTime(): Named<FallDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetryDatas = generateRandomTelemetryDatas(
            number = 5,
            isFallDetected = true
        )
        val source = FallDetectionMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetryDatas.size + 1,
            telemetryDatas = telemetryDatas,
            expectedMetadataAfterProcessing = FallDetectionMetadata(
                eventState = DeadTimeEventState.WithinDeadTime(telemetryDatas.first().smoothingResult.telemetryTimestamp),
                fallConfidence = telemetryDatas.last().smoothingResult.fallConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetryDatas.last().numberOfPeopleOnFrame
            )
        )
        return named(
            "Fall detected ${telemetryDatas.size} times, but not passing deadTime of ${source.minEventSeconds}",
            source
        )
    }

    private fun detectedAndPassingDeadTime(): Named<FallDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetryDatas = generateRandomTelemetryDatas(
            number = 6,
            isFallDetected = true
        )
        val source = FallDetectionMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetryDatas.size - 1,
            telemetryDatas = telemetryDatas,
            expectedMetadataAfterProcessing = FallDetectionMetadata(
                eventState = DeadTimeEventState.Active,
                fallConfidence = telemetryDatas.last().smoothingResult.fallConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetryDatas.last().numberOfPeopleOnFrame
            )
        )
        return named(
            "Fall detected ${telemetryDatas.size} times, passing deadTime of ${source.minEventSeconds}",
            source
        )
    }

    private fun detectedButCancelled(): Named<FallDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val detectedTelemetriesData = generateRandomTelemetryDatas(
            number = 7,
            isFallDetected = true
        )
        val notDetectedTelemetryData = generateRandomTelemetryDatas(
            number = 1,
            isFallDetected = false,
            firstTelemetryTimestamp = detectedTelemetriesData.last().smoothingResult.telemetryTimestamp.plusSeconds(
                1
            )
        ).single()
        val source = FallDetectionMetadataSource(
            streamId = streamId,
            minEventSeconds = 1,
            telemetryDatas = detectedTelemetriesData + notDetectedTelemetryData,
            expectedMetadataAfterProcessing = FallDetectionMetadata(
                eventState = DeadTimeEventState.Inactive,
                fallConfidence = notDetectedTelemetryData.smoothingResult.fallConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = notDetectedTelemetryData.numberOfPeopleOnFrame
            )
        )
        return named(
            "Fall detected ${detectedTelemetriesData.size} times, but not detected in last telemetry",
            source
        )
    }

    private fun generateRandomTelemetryDatas(
        number: Int,
        isFallDetected: Boolean,
        firstTelemetryTimestamp: OffsetDateTime = OffsetDateTime.now()
    ) = List(number) {
        val fallConfidence = Random.nextFloat()
        val detectionThreshold = when {
            isFallDetected -> randomFloat(0f, fallConfidence)
            else -> randomFloat(fallConfidence, 1f)
        }
        SingleFallDetectionTelemetryData(
            smoothingResult = FallDetectionSmoothingResult(
                currentFallConfidence = fallConfidence,
                telemetryTimestamp = firstTelemetryTimestamp.plusSeconds(it.toLong()),
                detectionThreshold = detectionThreshold
            ),
            numberOfPeopleOnFrame = Random.nextInt(0, 10)
        )
    }

    private fun notDetected(): Named<FallDetectionMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetryDatas = generateRandomTelemetryDatas(
            number = 5,
            false
        )
        val source = FallDetectionMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetryDatas.size + 1,
            telemetryDatas = telemetryDatas,
            expectedMetadataAfterProcessing = FallDetectionMetadata(
                eventState = DeadTimeEventState.Inactive,
                fallConfidence = telemetryDatas.last().smoothingResult.fallConfidenceAsBigDecimal(),
                numberOfPeopleOnFrame = telemetryDatas.last().numberOfPeopleOnFrame
            )
        )
        return named("Fall not detected ${telemetryDatas.size} times", source)
    }
}

private fun FallDetectionSmoothingResult.fallConfidenceAsBigDecimal() = currentFallConfidence.toOutputBigDecimal()

data class FallDetectionMetadataSource(
    val streamId: String,
    val minEventSeconds: Int,
    val telemetryDatas: List<SingleFallDetectionTelemetryData>,
    val expectedMetadataAfterProcessing: FallDetectionMetadata
)

data class SingleFallDetectionTelemetryData(
    val smoothingResult: FallDetectionSmoothingResult,
    val numberOfPeopleOnFrame: Int
)
