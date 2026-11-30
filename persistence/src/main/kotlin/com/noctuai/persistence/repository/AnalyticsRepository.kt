package com.noctuai.persistence.repository

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.analytics.Analytics
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AnalyticsRepository : JpaRepository<Analytics, UUID> {
    fun findByStreamIdAndType(id: String, type: AnalyticsType): Analytics?

    fun findAllByEnabledTrue(): List<Analytics>
}
