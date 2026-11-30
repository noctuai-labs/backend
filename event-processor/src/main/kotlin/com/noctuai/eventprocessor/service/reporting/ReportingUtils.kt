package com.noctuai.eventprocessor.service.reporting

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal fun shouldSendReportingEvent(
    reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
    actualEventOccurrenceTime: Duration
): Boolean {
    val minimumOccurrenceTime = reportAnalyticsSettings.analysedTimeFrameSeconds.seconds *
        reportAnalyticsSettings.cumulativeEventOccurrenceTime.toDouble()
    return minimumOccurrenceTime <= actualEventOccurrenceTime
}
