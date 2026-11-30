package com.noctuai.eventprocessor.extensions

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeResultDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.BoundingBox
import com.noctuai.commons.types.Point
import com.noctuai.eventprocessor.model.falldetection.FallDetectionItem
import com.noctuai.eventprocessor.model.falldetection.FallDetectionTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeAnalyticsType
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeTelemetry
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeValue
import com.noctuai.persistence.model.analytics.Telemetry
import kotlin.math.max
import kotlin.math.min

val TelemetryBoundingBoxDTO.area get() = (bottomRight.x - topLeft.x) * (topLeft.y - bottomRight.y)

val TelemetryBoundingBoxDTO.xRange get() = topLeft.x..bottomRight.x
val TelemetryBoundingBoxDTO.yRange get() = bottomRight.y..topLeft.y

val TelemetryBoundingBoxDTO.bottomCenter
    get() = TelemetryPointDTO(x = (bottomRight.x + topLeft.x) / 2, y = bottomRight.y)

fun TelemetryBoundingBoxDTO.overlappingArea(other: TelemetryBoundingBoxDTO): Float {
    val overlappingXlength = min(bottomRight.x, other.bottomRight.x) - max(topLeft.x, other.topLeft.x)
    val overlappingYlength = min(topLeft.y, other.topLeft.y) - max(bottomRight.y, other.bottomRight.y)
    return if (overlappingXlength <= 0 || overlappingYlength <= 0) 0.0f else overlappingXlength * overlappingYlength
}

operator fun TelemetryBoundingBoxDTO.contains(point: TelemetryPointDTO) = point.x in xRange && point.y in yRange
operator fun TelemetryBoundingBoxDTO.contains(otherBBox: TelemetryBoundingBoxDTO) =
    overlappingArea(otherBBox) == otherBBox.area

fun TelemetryBoundingBoxDTO.toBoundingBox() = BoundingBox(
    topLeft = topLeft.toPointDTO(),
    bottomRight = bottomRight.toPointDTO()
)

private fun TelemetryPointDTO.toPointDTO() = Point(x = x.toDouble(), y = y.toDouble())

fun TelemetryDTO.toFallDetectionTelemetryOrNull(): FallDetectionTelemetry? {
    val fallDetectionValue = analytics.fallDetection?.value ?: return null
    return FallDetectionTelemetry(
        streamId = streamId,
        detectedPeople = fallDetectionValue.people
            .map { FallDetectionItem(fallConfidence = it.fallConfidence, bbox = it.bbox) },
        timestamp = timestamp
    )
}

fun TelemetryDTO.toFireSmokeTelemetryOrNull(): FireSmokeTelemetry? {
    val fireSmoke = analytics.fireSmoke
    val fireSmokeTunnel = analytics.fireSmokeTunnel
    return when {
        fireSmoke != null -> FireSmokeTelemetry(
            streamId = streamId,
            timestamp = timestamp,
            analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE,
            fire = fireSmoke.value.toFireValue(),
            smoke = fireSmoke.value.toSmokeValue(),
            settings = fireSmoke.settings
        )

        fireSmokeTunnel != null -> FireSmokeTelemetry(
            streamId = streamId,
            timestamp = timestamp,
            analyticsType = FireSmokeAnalyticsType.FIRE_SMOKE_TUNNEL,
            fire = fireSmokeTunnel.value.toFireValue(),
            smoke = fireSmokeTunnel.value.toSmokeValue(),
            settings = fireSmokeTunnel.settings
        )

        else -> null
    }
}

private fun TelemetryFireSmokeResultDTO.toFireValue() = FireSmokeValue(
    status = fireStatus,
    confidence = fireConfidence
)

private fun TelemetryFireSmokeResultDTO.toSmokeValue() = FireSmokeValue(
    status = smokeStatus,
    confidence = smokeConfidence
)

fun TelemetryDTO.containsAnalytics(analyticsType: AnalyticsType) = when (analyticsType) {
    AnalyticsType.FallDetection -> analytics.fallDetection != null
    AnalyticsType.BedExit -> analytics.bedExit != null
    AnalyticsType.PPE -> analytics.ppe != null
    AnalyticsType.FireSmoke -> analytics.fireSmoke != null
    AnalyticsType.FireSmokeTunnel -> analytics.fireSmokeTunnel != null
    AnalyticsType.FlareInspection -> analytics.flareInspection != null
    AnalyticsType.IntruderDetection -> analytics.intruderDetection != null
}

fun TelemetryDTO.toEntity() = Telemetry(
    streamId = streamId,
    timestamp = timestamp,
    telemetryData = this
)
