package com.noctuai.standalone.service.service.license

import jakarta.annotation.PostConstruct
import org.springframework.stereotype.Service

@Service
class OnStartupLicenseInitializer(
    private val licenseService: LicenseService
) : LicenseInitializer {

    @PostConstruct
    override fun initializeLicense() {
        licenseService.initializeLicense()
    }
}
