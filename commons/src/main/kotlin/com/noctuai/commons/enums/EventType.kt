package com.noctuai.commons.enums

enum class EventType(val analyticsType: AnalyticsType) {
    MISSING_VEST(AnalyticsType.PPE),
    MISSING_HARD_HAT(AnalyticsType.PPE),
    FALLEN(AnalyticsType.FallDetection),
    FIRE(AnalyticsType.FireSmoke),
    SMOKE(AnalyticsType.FireSmoke),
    FLARE_FIRE(AnalyticsType.FlareInspection),
    FLARE_SMOKE(AnalyticsType.FlareInspection),
    FIRE_TUNNEL(AnalyticsType.FireSmokeTunnel),
    SMOKE_TUNNEL(AnalyticsType.FireSmokeTunnel),
    BED_EXIT(AnalyticsType.BedExit),
    INTRUDER_DETECTION(AnalyticsType.IntruderDetection)
}
