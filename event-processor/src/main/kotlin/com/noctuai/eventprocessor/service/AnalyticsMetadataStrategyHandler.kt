package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.commons.utils.toEnumMap
import org.springframework.stereotype.Component

@Component
class AnalyticsMetadataStrategyHandler(
    analyticsMetadataServices: Set<AnalyticsMetadataService<*>>
) {
    private val metadataServices: Map<AnalyticsType, AnalyticsMetadataService<*>> = analyticsMetadataServices
        .flatMap { service -> service.supportedAnalytics.map { it to service } }
        .toEnumMap()

    fun strategyFor(analyticsType: AnalyticsType): AnalyticsMetadataService<*> =
        metadataServices[analyticsType] ?: throw UnsupportedAnalyticsOperationException(
            analyticsType = analyticsType,
            message = "No analytics metadata handler registered for analytics type: $analyticsType"
        )
}
