package com.noctuai.persistence.model.analytics.settings

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import java.io.Serializable
import java.math.BigDecimal

@Embeddable
data class ReportEventingAnalyticsSettings(
    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "analysed_time_frame_seconds")
    val analysedTimeFrameSeconds: Int = DEFAULT_ANALYSED_TIME_FRAME_SECONDS,

    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "reporting_enabled")
    val enabled: Boolean = false,

    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "cumulative_event_occurrence")
    val cumulativeEventOccurrence: BigDecimal = DEFAULT_CUMULATIVE_EVENT_OCCURRENCE,

    @Column(name = AnalyticsEventingSettings.COLUMN_PREFIX + "analysis_interval_seconds")
    val analysisIntervalSeconds: Int = DEFAULT_ANALYSIS_INTERVAL_SECONDS
) : Serializable {

    companion object {
        const val DEFAULT_ANALYSED_TIME_FRAME_SECONDS: Int = 300
        val DEFAULT_CUMULATIVE_EVENT_OCCURRENCE: BigDecimal = BigDecimal("0.5")
        const val DEFAULT_ANALYSIS_INTERVAL_SECONDS: Int = 300
    }
}
