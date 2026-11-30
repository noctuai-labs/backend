package com.noctuai.eventprocessor.sources

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.eventprocessor.model.AnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.FallDetectionAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.FireBasedAnalyticsDetectionSettingsCache
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.math.BigDecimal

object AnalyticsDetectionSettingsCacheServiceTestSources {

    fun analyticsDetectionSettingsTestInput() = generateTestInputs().map {
        it.toNamedAnalyticsDetectionInput()
    }

    private fun generateTestInputs() = listOf(
        AnalyticsDetectionSettingsCacheTestInput(
            analyticsType = AnalyticsType.FireSmokeTunnel,
            expectedAnalyticsDetectionSettingsCache = FireBasedAnalyticsDetectionSettingsCache(
                fireThreshold = BigDecimal("0.5"),
                smokeThreshold = BigDecimal("0.5")
            )
        ),
        AnalyticsDetectionSettingsCacheTestInput(
            analyticsType = AnalyticsType.FallDetection,
            expectedAnalyticsDetectionSettingsCache = FallDetectionAnalyticsDetectionSettingsCache(
                threshold = BigDecimal("0.5")
            )
        )
    )

    data class AnalyticsDetectionSettingsCacheTestInput(
        val analyticsType: AnalyticsType,
        val expectedAnalyticsDetectionSettingsCache: AnalyticsDetectionSettingsCache
    )

    private fun AnalyticsDetectionSettingsCacheTestInput.toNamedAnalyticsDetectionInput(): Named<AnalyticsDetectionSettingsCacheTestInput> =
        named(
            "Test analytics detection settings cache for $analyticsType",
            this
        )
}
