package com.noctuai.eventprocessor.service.firesmoke

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.metadata.DeadTimeEventState
import com.noctuai.eventprocessor.model.metadata.FireSmokeMetadata
import com.noctuai.eventprocessor.model.metadata.FireSmokeStates
import com.noctuai.eventprocessor.model.metadata.SingleFrameConfidences
import com.noctuai.eventprocessor.model.metadata.getNewState
import com.noctuai.eventprocessor.service.AnalyticsMetadataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class FireSmokeMetadataService : AnalyticsMetadataService<FireSmokeMetadata> {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> =
        enumSetOf(AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel)
    private val currentStreamsAnalyticsMetadata = ConcurrentHashMap<FireSmokeMetadataKey, FireSmokeMetadata>()

    override fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): FireSmokeMetadata {
        return currentStreamsAnalyticsMetadata[FireSmokeMetadataKey(streamId, analyticsType.toFireSmokeAnalyticsType())]
            ?: throw MetadataNotFoundException(streamId = streamId, analyticsType = analyticsType)
    }

    fun updateAnalyticsMetadata(telemetry: FireSmokeTelemetry, eventingSettings: AnalyticsEventingSettingsDTO) {
        val metadataKey = FireSmokeMetadataKey(telemetry.streamId, telemetry.analyticsType)
        val previousMetadata = currentStreamsAnalyticsMetadata[metadataKey]
        val newMetadata = calculateNewFireSmokeMetadata(
            telemetry = telemetry,
            previousMetadata = previousMetadata,
            deadTimeSeconds = eventingSettings.delayTimeSeconds.toLong()
        )

        currentStreamsAnalyticsMetadata[metadataKey] = newMetadata
        logger.debug {
            "FireSmoke metadata updated for stream ${telemetry.streamId}. " +
                "Old metadata: $previousMetadata, new metadata: $newMetadata"
        }
    }

    override fun removeStreamAnalyticsMetadata(streamId: String) {
        FireSmokeAnalyticsType.entries.forEach { analyticsType ->
            currentStreamsAnalyticsMetadata.remove(FireSmokeMetadataKey(streamId, analyticsType))
        }
        logger.info { "Removed FireSmoke metadata for stream with ID $streamId" }
    }

    private fun calculateNewFireSmokeMetadata(
        telemetry: FireSmokeTelemetry,
        previousMetadata: FireSmokeMetadata?,
        deadTimeSeconds: Long
    ): FireSmokeMetadata {
        val newSingleFrameConfidences = telemetry.toSingleFrameConfidences()
        val newFireSmokeStates = calculateNewFireSmokeStates(
            telemetry = telemetry,
            previousStates = previousMetadata?.smoothedEventStates,
            deadTimeSeconds = deadTimeSeconds
        )
        return FireSmokeMetadata(
            singleFrameConfidences = newSingleFrameConfidences,
            smoothedEventStates = newFireSmokeStates
        )
    }

    private fun FireSmokeTelemetry.toSingleFrameConfidences() = SingleFrameConfidences(
        fireConfidence = fire.confidence.toOutputBigDecimal(),
        smokeConfidence = smoke.confidence.toOutputBigDecimal()
    )

    private fun calculateNewFireSmokeStates(
        telemetry: FireSmokeTelemetry,
        previousStates: FireSmokeStates?,
        deadTimeSeconds: Long
    ): FireSmokeStates {
        val currentFireState = (previousStates?.fire ?: DeadTimeEventState.Inactive).getNewState(
            isEventDetected = telemetry.fire.status == TelemetryFireSmokeStatus.DETECTED,
            newEventTimestamp = telemetry.timestamp,
            deadTimeSeconds = deadTimeSeconds
        )

        val currentSmokeState = (previousStates?.smoke ?: DeadTimeEventState.Inactive).getNewState(
            isEventDetected = telemetry.smoke.status == TelemetryFireSmokeStatus.DETECTED,
            newEventTimestamp = telemetry.timestamp,
            deadTimeSeconds = deadTimeSeconds
        )

        return FireSmokeStates(fire = currentFireState, smoke = currentSmokeState)
    }

    private data class FireSmokeMetadataKey(val streamId: String, val analyticsType: FireSmokeAnalyticsType)

    private fun AnalyticsType.toFireSmokeAnalyticsType() = when (this) {
        AnalyticsType.FireSmoke -> FireSmokeAnalyticsType.FIRE_SMOKE
        AnalyticsType.FireSmokeTunnel -> FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL
        else -> throw UnsupportedAnalyticsOperationException(this)
    }
}
