package com.noctuai.eventprocessor.service.intruderdetection

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.toOutputBigDecimal
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.model.metadata.IntruderDetectionMetadata
import com.noctuai.eventprocessor.model.metadata.getNewState
import com.noctuai.eventprocessor.service.AnalyticsMetadataService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class IntruderDetectionMetadataService : AnalyticsMetadataService<IntruderDetectionMetadata> {
    private val logger = KotlinLogging.logger { }
    override val supportedAnalytics: Set<AnalyticsType> = enumSetOf(AnalyticsType.IntruderDetection)
    private val currentStreamsAnalyticsMetadata = ConcurrentHashMap<String, IntruderDetectionMetadata>()

    override fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): IntruderDetectionMetadata =
        currentStreamsAnalyticsMetadata[streamId] ?: throw MetadataNotFoundException(streamId, analyticsType)

    fun updateAnalyticsMetadata(
        telemetry: IntruderDetectionTelemetry,
        smoothingResult: IntruderDetectionSmoothingResult,
        eventingSettings: AnalyticsEventingSettingsDTO
    ) {
        val previousMetadata = currentStreamsAnalyticsMetadata[telemetry.streamId] ?: IntruderDetectionMetadata.Empty

        currentStreamsAnalyticsMetadata[telemetry.streamId] = IntruderDetectionMetadata(
            eventState = previousMetadata.eventState.getNewState(
                isEventDetected = smoothingResult.isIntrusionDetected,
                newEventTimestamp = telemetry.timestamp,
                deadTimeSeconds = eventingSettings.delayTimeSeconds.toLong()
            ),
            detectionConfidence = smoothingResult.detectionConfidence.toOutputBigDecimal(),
            numberOfPeopleOnFrame = telemetry.numberOfPeopleOnFrame
        )
    }

    override fun removeStreamAnalyticsMetadata(streamId: String) {
        currentStreamsAnalyticsMetadata.remove(streamId)
        logger.info { "Removed IntruderDetection metadata for stream with ID $streamId" }
    }
}
