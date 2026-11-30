package com.noctuai.eventprocessor.service.falldetection

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.eventprocessor.extensions.toAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.AnalyticsDetectionSettingsCache
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.repository.AnalyticsRepository
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class AnalyticsDetectionSettingsCacheService(
    private val analyticsRepository: AnalyticsRepository
) {
    private val analyticsDetectionSettingsPerStream =
        ConcurrentHashMap<String, ConcurrentHashMap<AnalyticsType, AnalyticsDetectionSettingsCache>>()

    fun getAnalyticsDetectionSettings(streamId: String, analyticsType: AnalyticsType): AnalyticsDetectionSettingsCache =
        analyticsDetectionSettingsPerStream
            .getOrPut(streamId) { ConcurrentHashMap() }
            .getOrPut(analyticsType) { getAnalyticsDetectionSettingsFromDB(streamId, analyticsType) }

    fun updateCachedSettings(analytics: Analytics, streamId: String) {
        val streamDetectionSettingsMap =
            analyticsDetectionSettingsPerStream.getOrPut(streamId) { ConcurrentHashMap() }
        streamDetectionSettingsMap[analytics.type] = analytics.toAnalyticsDetectionSettingsCache()
    }

    fun removeAnalyticsDetectionSettingsCacheForStream(streamId: String) {
        analyticsDetectionSettingsPerStream.remove(streamId)
    }

    private fun getAnalyticsDetectionSettingsFromDB(
        streamId: String,
        analyticsType: AnalyticsType
    ) = analyticsRepository.findByStreamIdAndType(streamId, analyticsType)
        ?.toAnalyticsDetectionSettingsCache()
        ?: throw AnalyticsNotFoundException(streamId = streamId, analyticsType = analyticsType)
}
