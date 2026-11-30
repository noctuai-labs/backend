package com.noctuai.eventprocessor.service.bedexit

import com.noctuai.commons.dto.event.BedExitEventSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.eventprocessor.exception.BedExitEventSettingsNotFoundException
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.repository.AnalyticsRepository
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class BedExitEventSettingsCache(
    private val analyticsRepository: AnalyticsRepository
) {
    private val bedExitSettingsCache = ConcurrentHashMap<String, BedExitEventSettingsDTO>()

    fun getBedExitSettings(streamId: String): BedExitEventSettingsDTO =
        bedExitSettingsCache.getOrPut(streamId) {
            val analytics = analyticsRepository.findByStreamIdAndType(streamId, AnalyticsType.BedExit)
                ?: throw AnalyticsNotFoundException(streamId, AnalyticsType.BedExit)

            (analytics as? BedExitAnalytics)
                ?.toBedExitEventSettingsDTO()
                ?: throw BedExitEventSettingsNotFoundException(streamId)
        }

    fun updateBedExitEventSettingsCache(
        streamId: String,
        analytics: BedExitAnalytics
    ) = bedExitSettingsCache.put(
        streamId,
        analytics.toBedExitEventSettingsDTO()
    )

    private fun BedExitAnalytics.toBedExitEventSettingsDTO() = BedExitEventSettingsDTO(
        minBedExitSeconds = minBedExitSeconds,
        minBedEnterSeconds = minBedEnterSeconds
    )

    fun removeBedExitSettings(streamId: String) = bedExitSettingsCache.remove(streamId)
}
