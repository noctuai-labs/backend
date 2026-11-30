package com.noctuai.persistence.extensions

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.BedExitAnalytics
import com.noctuai.persistence.model.analytics.FallDetectionAnalytics
import com.noctuai.persistence.model.analytics.FireSmokeAnalytics
import com.noctuai.persistence.model.analytics.FireSmokeTunnelAnalytics
import com.noctuai.persistence.model.analytics.FlareInspectionAnalytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import com.noctuai.persistence.model.analytics.PPEAnalytics

fun Analytics.Companion.forType(type: AnalyticsType, stream: Stream): Analytics = when (type) {
    AnalyticsType.FallDetection -> FallDetectionAnalytics(stream)
    AnalyticsType.BedExit -> BedExitAnalytics(stream)
    AnalyticsType.PPE -> PPEAnalytics(stream)
    AnalyticsType.FireSmoke -> FireSmokeAnalytics(stream)
    AnalyticsType.FlareInspection -> FlareInspectionAnalytics(stream)
    AnalyticsType.FireSmokeTunnel -> FireSmokeTunnelAnalytics(stream)
    AnalyticsType.IntruderDetection -> IntruderDetectionAnalytics(stream)
}
