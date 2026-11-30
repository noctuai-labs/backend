package com.noctuai.integrationtest.setup

import com.noctuai.standalone.service.service.AnalyticsLicenseService
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.springframework.boot.test.context.TestConfiguration

@TestConfiguration
class AvailableLicenseCountCleaningSetup(
    private val analyticsLicenseService: AnalyticsLicenseService
) : TestSetup {
    override fun afterEach() = runBlocking {
        analyticsLicenseService.getRegisteredAnalyticsTypes().forEach { analyticsType ->
            launch {
                analyticsLicenseService.getActiveStreamsForAnalytics(analyticsType).forEach { streamId ->
                    analyticsLicenseService.removeLicenseReservationForAnalytics(streamId, analyticsType)
                }
            }
        }
    }
}
