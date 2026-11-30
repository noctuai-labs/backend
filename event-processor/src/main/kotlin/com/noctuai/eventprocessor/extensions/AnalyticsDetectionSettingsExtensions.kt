package com.noctuai.eventprocessor.extensions

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.eventprocessor.model.FallDetectionAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.IntruderDetectionSettingsCache
import com.noctuai.eventprocessor.model.PPEAnalyticsAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.service.falldetection.AnalyticsDetectionSettingsCacheService
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.FallDetectionAnalytics
import com.noctuai.persistence.model.analytics.FireBasedAnalytics
import com.noctuai.persistence.model.analytics.FlareInspectionAnalytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.PPEAnalytics

fun Analytics.toAnalyticsDetectionSettingsCache() = when (this) {
    is FallDetectionAnalytics -> toSettingsCache()
    is FireBasedAnalytics -> toSettingsCache()
    is PPEAnalytics -> toSettingsCache()
    is FlareInspectionAnalytics -> toSettingsCache()
    is IntruderDetectionAnalytics -> toSettingsCache()
    else -> throw UnsupportedAnalyticsOperationException(this.type)
}

fun FallDetectionAnalytics.toSettingsCache(): FallDetectionAnalyticsDetectionSettingsCache =
    FallDetectionAnalyticsDetectionSettingsCache(threshold)

fun FireBasedAnalytics.toSettingsCache(): FireBasedAnalyticsDetectionSettingsCache =
    FireBasedAnalyticsDetectionSettingsCache(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold
    )

fun FlareInspectionAnalytics.toSettingsCache(): FireBasedAnalyticsDetectionSettingsCache =
    FireBasedAnalyticsDetectionSettingsCache(
        fireThreshold = fireThreshold,
        smokeThreshold = smokeThreshold
    )

fun PPEAnalytics.toSettingsCache(): PPEAnalyticsAnalyticsDetectionSettingsCache =
    PPEAnalyticsAnalyticsDetectionSettingsCache(
        hatThreshold = hatThreshold,
        vestThreshold = vestThreshold,
        personThreshold = personDetectionThreshold,
        trackedItems = trackedItems
    )

fun IntruderDetectionAnalytics.toSettingsCache(): IntruderDetectionSettingsCache =
    IntruderDetectionSettingsCache(
        intruderDetectionThreshold = intruderDetectionThreshold
    )

fun AnalyticsDetectionSettingsCacheService.getFallDetectionSettings(streamId: String) =
    getAnalyticsDetectionSettings(streamId, AnalyticsType.FallDetection) as FallDetectionAnalyticsDetectionSettingsCache

fun AnalyticsDetectionSettingsCacheService.getPPEDetectionSettings(streamId: String) =
    getAnalyticsDetectionSettings(streamId, AnalyticsType.PPE) as PPEAnalyticsAnalyticsDetectionSettingsCache

fun AnalyticsDetectionSettingsCacheService.getIntruderDetectionSettings(streamId: String) =
    getAnalyticsDetectionSettings(streamId, AnalyticsType.IntruderDetection) as IntruderDetectionSettingsCache

fun AnalyticsDetectionSettingsCacheService.getFireBasedSettings(streamId: String, analyticsType: AnalyticsType) =
    getAnalyticsDetectionSettings(streamId, analyticsType) as FireBasedAnalyticsDetectionSettingsCache
