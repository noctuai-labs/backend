package com.noctuai.persistence.repository

import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettings
import com.noctuai.persistence.model.analytics.settings.AnalyticsEventingSettingsId
import org.springframework.data.jpa.repository.JpaRepository

interface AnalyticsEventingSettingsRepository : JpaRepository<AnalyticsEventingSettings, AnalyticsEventingSettingsId> {
    fun findByReportingSettingsEnabledIsTrue(): List<AnalyticsEventingSettings>
}
