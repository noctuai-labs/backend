package com.noctuai.integrationtest.setup

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Import

@TestConfiguration
@Import(
    FlywaySetup::class,
    MockServerSetup::class,
    RestAssuredSetup::class,
    LicenseSkippingSetup::class
)
class FullIntegrationSetup(private val setups: List<TestSetup>) : TestSetup {
    override fun beforeEach() {
        setups.forEach { it.beforeEach() }
    }

    override fun afterEach() {
        setups.forEach { it.afterEach() }
    }

    override fun beforeAll() {
        setups.forEach { it.beforeAll() }
    }

    override fun afterAll() {
        setups.forEach { it.afterAll() }
    }
}
