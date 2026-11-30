package com.noctuai.eventprocessor.model.falldetection

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import java.time.OffsetDateTime

data class FallDetectionTelemetry(
    val streamId: String,
    val detectedPeople: List<FallDetectionItem>,
    val timestamp: OffsetDateTime
)

data class FallDetectionItem(
    val fallConfidence: Float,
    val bbox: TelemetryBoundingBoxDTO
)
