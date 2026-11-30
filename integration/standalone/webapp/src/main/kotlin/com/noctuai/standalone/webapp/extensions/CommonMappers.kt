package com.noctuai.standalone.webapp.extensions

import com.noctuai.commons.enums.AnalyticsType
import generated.com.noctuai.standalone.webapp.model.AnalyticsType as AnalyticsTypeInApi

fun AnalyticsTypeInApi.toModel() = when (this) {
    AnalyticsTypeInApi.FallDetection -> AnalyticsType.FallDetection
    AnalyticsTypeInApi.BedExit -> AnalyticsType.BedExit
    AnalyticsTypeInApi.PPE -> AnalyticsType.PPE
    AnalyticsTypeInApi.FireSmoke -> AnalyticsType.FireSmoke
    AnalyticsTypeInApi.FireSmokeTunnel -> AnalyticsType.FireSmokeTunnel
    AnalyticsTypeInApi.FlareInspection -> AnalyticsType.FlareInspection
    AnalyticsTypeInApi.IntruderDetection -> AnalyticsType.IntruderDetection
}

fun AnalyticsType.toApiModel() = when (this) {
    AnalyticsType.FallDetection -> AnalyticsTypeInApi.FallDetection
    AnalyticsType.BedExit -> AnalyticsTypeInApi.BedExit
    AnalyticsType.PPE -> AnalyticsTypeInApi.PPE
    AnalyticsType.FireSmoke -> AnalyticsTypeInApi.FireSmoke
    AnalyticsType.FireSmokeTunnel -> AnalyticsTypeInApi.FireSmokeTunnel
    AnalyticsType.FlareInspection -> AnalyticsTypeInApi.FlareInspection
    AnalyticsType.IntruderDetection -> AnalyticsTypeInApi.IntruderDetection
}
