package com.noctuai.commons.dto.analytics.settings

import com.fasterxml.jackson.annotation.JsonAutoDetect
import com.fasterxml.jackson.annotation.JsonProperty

@JsonAutoDetect(isGetterVisibility = JsonAutoDetect.Visibility.NONE)
data class AlarmingAnalyticsSettingsDTO(
    @field:JsonProperty(value = "isEnabled")
    val isEnabled: Boolean,
    val nextEventCooldownSeconds: Int
)
