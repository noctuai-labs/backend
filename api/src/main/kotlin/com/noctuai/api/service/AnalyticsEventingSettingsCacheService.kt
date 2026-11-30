package com.noctuai.api.service

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType

interface AnalyticsEventingSettingsCacheService {

    fun getEventingSettings(streamId: String, analyticsType: AnalyticsType): AnalyticsEventingSettingsDTO

    fun clearEventingSettings(streamId: String, analyticsType: AnalyticsType)

    fun updateEventingSettings(streamId: String, analyticsType: AnalyticsType, settings: AnalyticsEventingSettingsDTO)
}
