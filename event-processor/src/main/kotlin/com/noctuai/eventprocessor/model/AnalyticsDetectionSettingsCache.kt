package com.noctuai.eventprocessor.model

import com.noctuai.commons.enums.PPETrackedItem
import java.math.BigDecimal

sealed interface AnalyticsDetectionSettingsCache

data class FallDetectionAnalyticsDetectionSettingsCache(
    val threshold: BigDecimal
) : AnalyticsDetectionSettingsCache

data class FireBasedAnalyticsDetectionSettingsCache(
    val fireThreshold: BigDecimal,
    val smokeThreshold: BigDecimal
) : AnalyticsDetectionSettingsCache

data class PPEAnalyticsAnalyticsDetectionSettingsCache(
    val hatThreshold: BigDecimal,
    val vestThreshold: BigDecimal,
    val personThreshold: BigDecimal,
    val trackedItems: Set<PPETrackedItem>
) : AnalyticsDetectionSettingsCache

data class IntruderDetectionSettingsCache(
    val intruderDetectionThreshold: BigDecimal
) : AnalyticsDetectionSettingsCache
