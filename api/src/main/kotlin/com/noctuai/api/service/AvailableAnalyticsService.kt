package com.noctuai.api.service

import com.noctuai.commons.enums.AnalyticsType

interface AvailableAnalyticsService {
    fun getRegisteredAnalyticsTypes(): Set<AnalyticsType>

    fun getRemainingAvailableAnalytics(): Map<AnalyticsType, Int>

    fun getActiveAnalyticsForStream(streamId: String): Set<AnalyticsType>
}
