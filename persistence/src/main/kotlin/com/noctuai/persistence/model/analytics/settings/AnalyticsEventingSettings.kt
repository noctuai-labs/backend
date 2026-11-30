package com.noctuai.persistence.model.analytics.settings

import com.noctuai.persistence.model.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Embedded
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = AnalyticsEventingSettings.TABLE_NAME)
class AnalyticsEventingSettings(
    @EmbeddedId
    override val id: AnalyticsEventingSettingsId,

    @Column(name = COLUMN_PREFIX + "min_event_seconds")
    var minEventSeconds: Int = DEFAULT_MIN_EVENT_SECONDS,

    @Embedded
    var reportingSettings: ReportEventingAnalyticsSettings = ReportEventingAnalyticsSettings(),

    @Embedded
    var alarmingSettings: AlarmEventingAnalyticsSettings = AlarmEventingAnalyticsSettings()
) : BaseEntity<AnalyticsEventingSettingsId>() {

    override fun toString() = "AnalyticsEventingSettings(" +
        "id=$id, " +
        "minEventSeconds=$minEventSeconds, " +
        "reportingSettings=$reportingSettings, " +
        "alarmingSettings=$alarmingSettings, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        const val COLUMN_PREFIX = "aes_"
        const val TABLE_NAME = "analytics_eventing_settings"

        const val DEFAULT_MIN_EVENT_SECONDS: Int = 5
    }
}
