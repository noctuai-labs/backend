package com.noctuai.integrationtest.setup

import com.noctuai.integrationtest.starter.MockServerStarter
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.test.context.TestConfiguration

@TestConfiguration
class MockServerSetup : TestSetup {
    private val logger = KotlinLogging.logger { }

    override fun afterEach() {
        logger.info { "Resetting mockserver client as @AfterEach callback" }
        MockServerStarter.client.reset()
    }
}
