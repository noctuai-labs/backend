package com.noctuai.integrationtest.setup.annotation

import com.noctuai.integrationtest.setup.AvailableLicenseCountCleaningSetup
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource

@TestPropertySource(
    properties = [
        "application.licensing.type=offline",
        "test-application.mock-license-service=false"
    ]
)
@Import(AvailableLicenseCountCleaningSetup::class)
annotation class OfflineLicenseTest

@TestPropertySource(
    properties = [
        "application.licensing.type=online",
        "test-application.mock-license-service=false"
    ]
)
annotation class OnlineLicenseTest
