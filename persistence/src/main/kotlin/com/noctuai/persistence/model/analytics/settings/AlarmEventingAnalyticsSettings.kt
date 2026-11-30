package com.noctuai.persistence.model.analytics.settings

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import java.io.Serializable

@Embeddable
data class AlarmEventingAnalyticsSettings(
    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "next_event_cooldown_seconds")
    val nextEventCooldownSeconds: Int = DEFAULT_NEXT_EVENT_COOLDOWN_SECONDS,

    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "alarming_enabled")
    val enabled: Boolean = true
) : Serializable {
    companion object {
        const val DEFAULT_NEXT_EVENT_COOLDOWN_SECONDS: Int = 5
    }
}
