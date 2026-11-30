package com.noctuai.standalone.webapp.model

import com.noctuai.eventprocessor.model.SampleAnalyticsType

enum class SampleAnalyticsTypeDTO(val sampleAnalyticsType: SampleAnalyticsType) {
    FireSmoke(SampleAnalyticsType.FireSmoke),
    FireSmokeTunnel(SampleAnalyticsType.FireSmokeTunnel),
    FlareInspection(SampleAnalyticsType.FlareInspection),
    FallDetection(SampleAnalyticsType.FallDetection),
    PPE(SampleAnalyticsType.PPE),
    IntruderDetection(SampleAnalyticsType.IntruderDetection)
}
