package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType

interface AlarmingEventService {
    val supportedAnalytics: Set<AnalyticsType>

    fun disableAlarmingForStream(streamId: String)
}
