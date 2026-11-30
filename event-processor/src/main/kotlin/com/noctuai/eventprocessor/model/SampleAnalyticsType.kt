package com.noctuai.eventprocessor.model

import com.noctuai.commons.enums.AnalyticsType

enum class SampleAnalyticsType(val analyticsType: AnalyticsType) {
    FallDetection(AnalyticsType.FallDetection),
    FireSmoke(AnalyticsType.FireSmoke),
    FireSmokeTunnel(AnalyticsType.FireSmokeTunnel),
    FlareInspection(AnalyticsType.FlareInspection),
    BedExit(AnalyticsType.BedExit),
    PPE(AnalyticsType.PPE),
    IntruderDetection(AnalyticsType.IntruderDetection)
}
