package com.noctuai.commons.dto.analytics.settings

data class AnalyticsEventingSettingsDTO(
    val delayTimeSeconds: Int,
    val reportingSettings: ReportingAnalyticsSettingsDTO,
    val alarmingSettings: AlarmingAnalyticsSettingsDTO
)
