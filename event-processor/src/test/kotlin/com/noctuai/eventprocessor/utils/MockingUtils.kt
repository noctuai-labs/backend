package com.noctuai.eventprocessor.utils

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.eventprocessor.service.ProcessingLoadType
import com.noctuai.eventprocessor.service.TelemetryProcessor
import io.mockk.every
import io.mockk.mockk

inline fun <reified T : TelemetryProcessor> processorMockK(
    vararg analytics: AnalyticsType,
    loadType: ProcessingLoadType = ProcessingLoadType.CPU
): T = mockk {
    every { supportedAnalytics } returns analytics.toSet()
    every { mainLoadType } returns loadType
}
