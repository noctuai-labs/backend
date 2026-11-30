package com.noctuai.standalone.service.service.analytics

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsSettingsNotFoundException
import com.noctuai.commons.types.StreamAnalyticsIds
import com.noctuai.eventprocessor.extensions.toDTO
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class AnalyticsEventingSettingsCacheServiceImpl(
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository
) : AnalyticsEventingSettingsCacheService {
    private val logger = KotlinLogging.logger { }
    private val analyticsSettingsCache = ConcurrentHashMap<StreamAnalyticsIds, AnalyticsEventingSettingsDTO>()

    override fun getEventingSettings(streamId: String, analyticsType: AnalyticsType): AnalyticsEventingSettingsDTO =
        analyticsSettingsCache.getOrPut(StreamAnalyticsIds(streamId, analyticsType)) {
            getEventingSettingsFromDB(streamId, analyticsType)
                .also { logger.info { "Added [ $analyticsType ] analytics settings for stream [ $streamId ] to cache" } }
        }

    override fun clearEventingSettings(streamId: String, analyticsType: AnalyticsType) {
        analyticsSettingsCache.remove(StreamAnalyticsIds(streamId, analyticsType))
    }

    override fun updateEventingSettings(
        streamId: String,
        analyticsType: AnalyticsType,
        settings: AnalyticsEventingSettingsDTO
    ) {
        analyticsSettingsCache[StreamAnalyticsIds(streamId, analyticsType)] = settings
    }

    private fun getEventingSettingsFromDB(
        streamId: String,
        analyticsType: AnalyticsType
    ): AnalyticsEventingSettingsDTO = analyticsEventingSettingsRepository
        .findByIdOrNull(AnalyticsEventingSettingsId(streamId, analyticsType))
        ?.toDTO()
        ?: throw AnalyticsSettingsNotFoundException(streamId, analyticsType)
}
