package com.noctuai.eventprocessor.sources

import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionTelemetry
import com.noctuai.eventprocessor.service.intruderdetection.IntruderDetectionSmoothingResult

data class IntruderDetectionSingleTelemetryInput(
    val telemetry: IntruderDetectionTelemetry,
    val smoothingResult: IntruderDetectionSmoothingResult
)
