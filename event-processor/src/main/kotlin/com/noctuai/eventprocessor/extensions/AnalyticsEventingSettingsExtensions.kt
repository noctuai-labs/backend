package com.noctuai.eventprocessor.extensions

import com.noctuai.commons.dto.analytics.settings.AlarmingAnalyticsSettingsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.persistence.model.analytics.settings.AlarmEventingAnalyticsSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.ReportEventingAnalyticsSettings

fun AnalyticsEventingSettings.updateWith(analyticsEventingSettingsDTO: AnalyticsEventingSettingsDTO): EventingSettingsUpdateResult {
    val newReportingSettings = analyticsEventingSettingsDTO.reportingSettings.toEntity()
    val hasReportingSettingsChanged = !reportingSettings.isEqualToIgnoringScales(newReportingSettings)

    apply {
        minEventSeconds = analyticsEventingSettingsDTO.delayTimeSeconds
        alarmingSettings = analyticsEventingSettingsDTO.alarmingSettings.toEntity()
        reportingSettings = analyticsEventingSettingsDTO.reportingSettings.toEntity()
    }
    return EventingSettingsUpdateResult(
        updatedEntity = this,
        hasReportingSettingsChanged = hasReportingSettingsChanged
    )
}

private fun ReportEventingAnalyticsSettings.isEqualToIgnoringScales(other: ReportEventingAnalyticsSettings) =
    enabled == other.enabled &&
        analysedTimeFrameSeconds == other.analysedTimeFrameSeconds &&
        analysisIntervalSeconds == other.analysisIntervalSeconds &&
        cumulativeEventOccurrence.stripTrailingZeros() == other.cumulativeEventOccurrence.stripTrailingZeros()

data class EventingSettingsUpdateResult(
    val updatedEntity: AnalyticsEventingSettings,
    val hasReportingSettingsChanged: Boolean
)

private fun ReportingAnalyticsSettingsDTO.toEntity() = ReportEventingAnalyticsSettings(
    enabled = isEnabled,
    analysedTimeFrameSeconds = analysedTimeFrameSeconds,
    cumulativeEventOccurrence = cumulativeEventOccurrenceTime,
    analysisIntervalSeconds = analysisIntervalSeconds
)

private fun AlarmingAnalyticsSettingsDTO.toEntity() = AlarmEventingAnalyticsSettings(
    enabled = isEnabled,
    nextEventCooldownSeconds = nextEventCooldownSeconds
)

fun AnalyticsEventingSettings.toDTO() = AnalyticsEventingSettingsDTO(
    delayTimeSeconds = minEventSeconds,
    reportingSettings = reportingSettings.toDTO(),
    alarmingSettings = alarmingSettings.toDTO()
)

fun AlarmEventingAnalyticsSettings.toDTO() = AlarmingAnalyticsSettingsDTO(
    isEnabled = enabled,
    nextEventCooldownSeconds = nextEventCooldownSeconds
)

fun ReportEventingAnalyticsSettings.toDTO() = ReportingAnalyticsSettingsDTO(
    isEnabled = enabled,
    cumulativeEventOccurrenceTime = cumulativeEventOccurrence,
    analysisIntervalSeconds = analysisIntervalSeconds,
    analysedTimeFrameSeconds = analysedTimeFrameSeconds
)
