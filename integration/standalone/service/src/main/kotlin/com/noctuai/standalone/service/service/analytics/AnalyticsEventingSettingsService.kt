package com.noctuai.standalone.service.service.analytics

import com.noctuai.api.service.AnalyticsEventingSettingsCacheService
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsSettingsAlreadyExistsException
import com.noctuai.commons.exception.AnalyticsSettingsNotFoundException
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.eventprocessor.extensions.toDTO
import com.noctuai.eventprocessor.extensions.updateWith
import com.noctuai.eventprocessor.service.AlarmingEventStrategyHandler
import com.noctuai.eventprocessor.service.reporting.ReportingJobOrchestrationService
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import com.noctuai.persistence.repository.AnalyticsEventingSettingsRepository
import com.noctuai.persistence.repository.StreamRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class AnalyticsEventingSettingsService(
    private val streamRepository: StreamRepository,
    private val analyticsEventingSettingsRepository: AnalyticsEventingSettingsRepository,
    private val analyticsEventingSettingsCacheService: AnalyticsEventingSettingsCacheService,
    private val reportingJobOrchestrationService: ReportingJobOrchestrationService,
    private val alarmingEventStrategyHandler: AlarmingEventStrategyHandler
) {
    private val logger = KotlinLogging.logger { }

    fun addInitialAnalyticsEventingSettings(streamId: String, analyticsType: AnalyticsType) {
        logger.info { "Creating initial analytics $analyticsType eventing settings for streamId: $streamId" }
        val settingsId = AnalyticsEventingSettingsId(streamId, analyticsType)
        if (analyticsEventingSettingsRepository.existsById(settingsId)) {
            throw AnalyticsSettingsAlreadyExistsException(streamId, analyticsType)
        }
        val settings = AnalyticsEventingSettings(AnalyticsEventingSettingsId(streamId, analyticsType))
        analyticsEventingSettingsRepository.save(settings)
        analyticsEventingSettingsCacheService.updateEventingSettings(streamId, analyticsType, settings.toDTO())
    }

    fun getEventingSettings(streamId: String, analyticsType: AnalyticsType): AnalyticsEventingSettingsDTO =
        analyticsEventingSettingsRepository
            .findByIdOrNull(AnalyticsEventingSettingsId(streamId, analyticsType))
            ?.toDTO()
            ?: throw AnalyticsSettingsNotFoundException(streamId, analyticsType)

    fun updateEventingSettings(
        streamId: String,
        analyticsType: AnalyticsType,
        updatedSettings: AnalyticsEventingSettingsDTO
    ): AnalyticsEventingSettingsDTO {
        val stream = streamRepository.findByIdOrNull(streamId) ?: throw StreamNotFoundException(streamId)
        val analyticsEventingSettings = analyticsEventingSettingsRepository
            .findByIdOrNull(AnalyticsEventingSettingsId(streamId, analyticsType))
            ?: throw AnalyticsSettingsNotFoundException(streamId, analyticsType)
        val updateResult = analyticsEventingSettings.updateWith(updatedSettings)

        logger.info { "Updating analytics settings for analytics [ $analyticsType ] and stream [ $streamId ]" }
        val savedSettings = analyticsEventingSettingsRepository.save(analyticsEventingSettings).toDTO()
        analyticsEventingSettingsCacheService.updateEventingSettings(streamId, analyticsType, savedSettings)
        reportingJobOrchestrationService.updateScheduledReportProcessing(
            stream = stream,
            analyticsType = analyticsType,
            reportingSettings = savedSettings.reportingSettings,
            hasSettingsChanged = updateResult.hasReportingSettingsChanged
        )
        if (!analyticsEventingSettings.alarmingSettings.enabled) {
            alarmingEventStrategyHandler.strategyFor(analyticsType).disableAlarmingForStream(streamId)
        }
        return savedSettings
    }

    fun removeEventingSettings(streamId: String, analyticsType: AnalyticsType) {
        logger.info { "Removing $analyticsType eventing settings for streamId: $streamId" }
        analyticsEventingSettingsRepository.deleteById(AnalyticsEventingSettingsId(streamId, analyticsType))
        analyticsEventingSettingsCacheService.clearEventingSettings(streamId, analyticsType)
    }
}
