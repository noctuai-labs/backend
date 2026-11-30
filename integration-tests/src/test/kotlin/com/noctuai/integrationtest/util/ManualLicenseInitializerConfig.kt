package com.noctuai.integrationtest.util

import com.ninjasquad.springmockk.MockkBean
import com.noctuai.standalone.service.service.license.LicenseInitializer
import com.noctuai.standalone.service.service.license.LicenseService
import com.noctuai.standalone.service.service.license.OnStartupLicenseInitializer
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

@TestConfiguration
@MockkBean(OnStartupLicenseInitializer::class)
class ManualLicenseInitializerConfig(private val licenseService: LicenseService) {

    @Bean
    @Primary
    fun licenseInitializer(): LicenseInitializer = object : LicenseInitializer {
        override fun initializeLicense() {
            licenseService.initializeLicense()
        }
    }
}
