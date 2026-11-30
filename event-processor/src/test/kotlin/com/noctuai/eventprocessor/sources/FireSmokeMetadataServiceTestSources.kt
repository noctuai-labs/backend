package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.collection.createFireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FireSmokeMetadata
import com.noctuai.eventprocessor.model.metadata.FireSmokeStates
import com.noctuai.eventprocessor.model.metadata.SingleFrameConfidences
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

object FireSmokeMetadataServiceTestSources {

    fun fireSmokeUpdateSource(analyticsType: FireSmokeAnalyticsType) = listOf(
        fireAndSmokeNotDetected(analyticsType),
        detectedButNotPassingDeadTime(analyticsType),
        detectedAndPassingDeadTime(analyticsType),
        detectedButCancelled(analyticsType),
        fireDetectedSmokeNotDetected(analyticsType),
        smokeDetectedFireNotDetected(analyticsType)
    )

    private fun detectedButNotPassingDeadTime(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 4,
            fireStatus = TelemetryFireSmokeStatus.DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED
        )
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetries.size + 1,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = telemetries.last().fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = telemetries.last().smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.WithinDeadTime(telemetries.first().timestamp),
                    smoke = DeadTimeEventState.WithinDeadTime(telemetries.first().timestamp)
                )
            )
        )
        return named(
            "FireSmoke detected ${telemetries.size} times, but not passing deadTime of ${source.minEventSeconds} seconds",
            source
        )
    }

    private fun detectedAndPassingDeadTime(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 3,
            fireStatus = TelemetryFireSmokeStatus.DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED
        )
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetries.size - 1,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = telemetries.last().fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = telemetries.last().smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Active,
                    smoke = DeadTimeEventState.Active
                )
            )
        )
        return named(
            "FireSmoke detected ${telemetries.size} times, passing deadTime of ${source.minEventSeconds} seconds",
            source
        )
    }

    private fun fireAndSmokeNotDetected(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 2,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED
        )
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetries.size - 1,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = telemetries.last().fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = telemetries.last().smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Inactive,
                    smoke = DeadTimeEventState.Inactive
                )
            )
        )
        return named("Fire and smoke not detected", source)
    }

    private fun detectedButCancelled(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val detectedTelemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 3,
            fireStatus = TelemetryFireSmokeStatus.DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED
        )
        val notDetectedTelemetry = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 1,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            firstTelemetryTimestamp = detectedTelemetries.last().timestamp.plusSeconds(1)
        ).single()
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = 1,
            telemetries = detectedTelemetries + notDetectedTelemetry,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = notDetectedTelemetry.fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = notDetectedTelemetry.smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Inactive,
                    smoke = DeadTimeEventState.Inactive
                )
            )
        )
        return named(
            "FireSmoke detected ${detectedTelemetries.size} times, but not detected in last telemetry",
            source
        )
    }

    private fun fireDetectedSmokeNotDetected(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 3,
            fireStatus = TelemetryFireSmokeStatus.DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED
        )
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetries.size - 1,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = telemetries.last().fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = telemetries.last().smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Active,
                    smoke = DeadTimeEventState.Inactive
                )
            )
        )
        return named("Fire detected ${telemetries.size} times, but smoke not detected", source)
    }

    private fun smokeDetectedFireNotDetected(analyticsType: FireSmokeAnalyticsType): Named<FireSmokeMetadataSource> {
        val streamId = UUID.randomUUID().toString()
        val telemetries = generateRandomFireSmokeTelemetries(
            analyticsType = analyticsType,
            streamId = streamId,
            number = 3,
            fireStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
            smokeStatus = TelemetryFireSmokeStatus.DETECTED
        )
        val source = FireSmokeMetadataSource(
            streamId = streamId,
            minEventSeconds = telemetries.size - 1,
            telemetries = telemetries,
            expectedMetadataAfterProcessing = FireSmokeMetadata(
                singleFrameConfidences = SingleFrameConfidences(
                    fireConfidence = telemetries.last().fire.confidence.toOutputBigDecimal(),
                    smokeConfidence = telemetries.last().smoke.confidence.toOutputBigDecimal()
                ),
                smoothedEventStates = FireSmokeStates(
                    fire = DeadTimeEventState.Inactive,
                    smoke = DeadTimeEventState.Active
                )
            )
        )
        return named("Smoke detected ${telemetries.size} times, but fire not detected", source)
    }

    private fun generateRandomFireSmokeTelemetries(
        analyticsType: FireSmokeAnalyticsType,
        streamId: String,
        number: Int,
        fireStatus: TelemetryFireSmokeStatus = TelemetryFireSmokeStatus.DETECTED,
        smokeStatus: TelemetryFireSmokeStatus = TelemetryFireSmokeStatus.DETECTED,
        firstTelemetryTimestamp: OffsetDateTime = OffsetDateTime.now()
    ) = List(number) {
        createFireSmokeTelemetry(
            streamId = streamId,
            analyticsType = analyticsType,
            fireStatus = fireStatus,
            smokeStatus = smokeStatus,
            timestamp = firstTelemetryTimestamp + it.seconds
        )
    }

    data class FireSmokeMetadataSource(
        val streamId: String,
        val minEventSeconds: Int,
        val telemetries: List<FireSmokeTelemetry>,
        val expectedMetadataAfterProcessing: FireSmokeMetadata
    )
}
