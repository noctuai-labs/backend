package com.noctuai.integrationtest.setup

import com.ninjasquad.springmockk.MockkBean
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.service.license.LicenseService
import com.noctuai.standalone.service.service.license.state.OfflineLicenseValidationState
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.every
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

@TestConfiguration
@ConditionalOnProperty("test-application.mock-license-service", havingValue = "true")
class LicenseSkippingSetup(
    @MockkBean private val analyticsLicenseService: AnalyticsLicenseService
) : TestSetup {
    private val logger = io.github.oshai.kotlinlogging.KotlinLogging.logger { }

    init {
        logger.info { "Using @MockKBean for ${LicenseService::class.simpleName}" }
    }

    override fun afterEach() {
        clearMocks(analyticsLicenseService)
    }

    fun mockAvailableAnalytics(analyticsType: AnalyticsType) {
        every { analyticsLicenseService.getRegisteredAnalyticsTypes() } returns enumSetOf(analyticsType)
        coEvery {
            analyticsLicenseService.reserveLicenseForAnalytics(any(), analyticsType)
        } answers { setOf(firstArg()) }
    }

    fun mockAvailableAnalytics(analyticsTypes: Iterable<AnalyticsType>) {
        every { analyticsLicenseService.getRegisteredAnalyticsTypes() } returns analyticsTypes.toSet()
        analyticsTypes.forEach {
            coEvery {
                analyticsLicenseService.reserveLicenseForAnalytics(any(), it)
            } answers { setOf(firstArg()) }
        }
    }

    fun mockAnalyticsForStream(streamId: String, analyticsType: AnalyticsType) {
        every { analyticsLicenseService.getActiveAnalyticsForStream(streamId) } returns enumSetOf(analyticsType)
    }

    @Bean
    @Primary
    fun mockedOfflineLicenseBean(): LicenseService = object : LicenseService() {
        override val licenseValidationState = OfflineLicenseValidationState.Valid(null)
        override fun initializeLicense() = Unit
    }
}
