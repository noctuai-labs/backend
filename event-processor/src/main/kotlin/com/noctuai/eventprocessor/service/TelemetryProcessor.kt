package com.noctuai.eventprocessor.service

import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType

interface TelemetryProcessor {
    val supportedAnalytics: Set<AnalyticsType>

    val mainLoadType: ProcessingLoadType
        get() = ProcessingLoadType.CPU

    suspend fun processTelemetry(telemetryPayload: TelemetryDTO)
}

enum class ProcessingLoadType { CPU, IO }
