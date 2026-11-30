package com.noctuai.commons.dto.analytics.settings

import com.fasterxml.jackson.annotation.JsonAutoDetect
import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

@JsonAutoDetect(isGetterVisibility = JsonAutoDetect.Visibility.NONE)
data class ReportingAnalyticsSettingsDTO(
    @field:JsonProperty(value = "isEnabled")
    val isEnabled: Boolean,
    val analysedTimeFrameSeconds: Int,
    val cumulativeEventOccurrenceTime: BigDecimal,
    val analysisIntervalSeconds: Int
)
