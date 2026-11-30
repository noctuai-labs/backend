package com.noctuai.standalone.webapp.model

import com.noctuai.commons.enums.AnalyticsType

data class SwitchAnalyticsDTO(
    val enabled: Boolean
)

data class SwitchAnalyticsResponseDTO(
    val enabledAnalytics: List<AnalyticsType>
)
