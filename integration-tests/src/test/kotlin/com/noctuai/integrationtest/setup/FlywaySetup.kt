package com.noctuai.integrationtest.setup

import io.github.oshai.kotlinlogging.KotlinLogging
import org.flywaydb.core.Flyway
import org.springframework.boot.test.context.TestConfiguration

@TestConfiguration
class FlywaySetup(private val flyway: Flyway) : TestSetup {
    private val logger = KotlinLogging.logger { }

    override fun afterEach() {
        logger.info { "Resetting DB state using Flyway migration as @AfterEach callback" }
        flyway.clean()
        flyway.migrate()
        logger.info { "After clearing DB state using Flyway setup" }
    }
}
