package com.noctuai.eventprocessor.service

import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.analytics.Telemetry

interface ReportingEventService {
    val supportedAnalytics: Set<AnalyticsType>

    fun processPotentialReport(
        streamId: String,
        streamName: String,
        analysedTelemetriesSortedByTimestamp: List<Telemetry>,
        reportAnalyticsSettings: ReportingAnalyticsSettingsDTO,
        analyticsType: AnalyticsType
    )
}
