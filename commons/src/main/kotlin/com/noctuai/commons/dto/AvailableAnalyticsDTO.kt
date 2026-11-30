package com.noctuai.commons.dto

import com.noctuai.commons.enums.AnalyticsType

data class AvailableAnalyticsDTO(
    val availableAnalyticsLicenses: Map<AnalyticsType, Int>
)
