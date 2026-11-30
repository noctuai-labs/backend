package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import org.springframework.stereotype.Component

@Component
class AlarmingEventStrategyHandler(
    alarmingEventServices: Set<AlarmingEventService>
) {
    private val eventServices = alarmingEventServices
        .flatMap { service -> service.supportedAnalytics.map { it to service } }
        .toMap()

    fun strategyFor(analyticsType: AnalyticsType): AlarmingEventService =
        eventServices[analyticsType] ?: throw UnsupportedAnalyticsOperationException(
            analyticsType = analyticsType,
            message = "No alarming event service handler registered for analytics type: $analyticsType"
        )
}
