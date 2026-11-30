package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.metadata.FallDetectionMetadata
import com.noctuai.eventprocessor.model.metadata.getNewState
import com.noctuai.eventprocessor.service.AnalyticsMetadataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class FallDetectionMetadataService : AnalyticsMetadataService<FallDetectionMetadata> {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.FallDetection)
    private val currentStreamsAnalyticsMetadata = ConcurrentHashMap<String, FallDetectionMetadata>()

    override fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): FallDetectionMetadata =
        currentStreamsAnalyticsMetadata[streamId] ?: throw MetadataNotFoundException(streamId, analyticsType)

    override fun removeStreamAnalyticsMetadata(streamId: String) {
        currentStreamsAnalyticsMetadata.remove(streamId)
        logger.info { "Removed FallDetection metadata for stream with ID $streamId" }
    }

    fun notifyAboutTelemetryUpdate(
        streamId: String,
        fallDetectionSmoothingResult: FallDetectionSmoothingResult,
        numberOfPeopleOnFrame: Int,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) {
        val previousMetadata = currentStreamsAnalyticsMetadata[streamId] ?: FallDetectionMetadata.Empty
        currentStreamsAnalyticsMetadata[streamId] = FallDetectionMetadata(
            eventState = previousMetadata.eventState.getNewState(
                isEventDetected = fallDetectionSmoothingResult.isFallDetected,
                newEventTimestamp = fallDetectionSmoothingResult.telemetryTimestamp,
                deadTimeSeconds = eventingSettings.delayTimeSeconds.toLong()
            ),
            fallConfidence = fallDetectionSmoothingResult.currentFallConfidence.toOutputBigDecimal(),
            numberOfPeopleOnFrame = numberOfPeopleOnFrame
        )
    }
}
