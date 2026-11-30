package com.noctuai.loadbalancer.kafka.model.settings

import com.noctuai.commons.enums.AnalyticsType

data class AnalyticsSettingsMap(
    val map: Map<AnalyticsType, AnalyticsSettingsDTO>
) : Map<AnalyticsType, AnalyticsSettingsDTO> by map

fun Map<AnalyticsType, AnalyticsSettingsDTO>.asAnalyticsSettingsMap() = AnalyticsSettingsMap(this)
