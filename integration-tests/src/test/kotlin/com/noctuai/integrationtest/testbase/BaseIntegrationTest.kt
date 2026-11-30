package com.noctuai.integrationtest.testbase

import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.TestSetup
import com.noctuai.integrationtest.starter.HiveMQStarter
import com.noctuai.integrationtest.starter.PostgreSQLStarter
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.kafka.test.context.EmbeddedKafka
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.annotation.DirtiesContext.ClassMode
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource

@SpringBootTest
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
@Import(FullIntegrationSetup::class)
@ActiveProfiles("test")
@EmbeddedKafka(bootstrapServersProperty = "application.kafka.bootstrap-servers")
abstract class BaseIntegrationTest(private val testSetup: TestSetup) : PostgreSQLStarter, HiveMQStarter {
    @BeforeEach
    fun beforeEach() {
        testSetup.beforeEach()
    }

    @AfterEach
    fun afterEach() {
        testSetup.afterEach()
    }

    @BeforeAll
    fun beforeAll() {
        testSetup.beforeAll()
    }

    @AfterAll
    fun afterAll() {
        testSetup.afterAll()
    }
}

@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = ["test-application.mock-license-service=true"])
abstract class UnsecuredIntegrationTest(setup: TestSetup) : BaseIntegrationTest(setup)

@AutoConfigureMockMvc(addFilters = true)
abstract class SecuredIntegrationTest(setup: TestSetup) : BaseIntegrationTest(setup)
