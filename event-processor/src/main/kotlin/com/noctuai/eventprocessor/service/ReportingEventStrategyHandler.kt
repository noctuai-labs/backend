package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import org.springframework.stereotype.Component

@Component
class ReportingEventStrategyHandler(
    reportingEventServices: Set<ReportingEventService>
) {

    private val reportingServices = reportingEventServices
        .flatMap { service -> service.supportedAnalytics.map { it to service } }
        .toMap()

    fun strategyFor(analyticsType: AnalyticsType): ReportingEventService =
        reportingServices[analyticsType] ?: throw UnsupportedAnalyticsOperationException(
            analyticsType = analyticsType,
            message = "No reporting service handler registered for analytics type: $analyticsType"
        )
}
