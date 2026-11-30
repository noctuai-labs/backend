package com.noctuai.integrationtest.setup

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.oshai.kotlinlogging.KotlinLogging
import io.restassured.config.ObjectMapperConfig
import io.restassured.module.mockmvc.RestAssuredMockMvc
import io.restassured.module.mockmvc.config.RestAssuredMockMvcConfig
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.test.web.servlet.MockMvc

@TestConfiguration
class RestAssuredSetup(private val mockMvc: MockMvc, private val objectMapper: ObjectMapper) : TestSetup {
    private val logger = KotlinLogging.logger { }

    override fun beforeAll() {
        logger.info { "Setting up Rest Assured Mock MVC as @BeforeAll callback" }
        RestAssuredMockMvc.config = RestAssuredMockMvcConfig()
            .objectMapperConfig(
                ObjectMapperConfig().jackson2ObjectMapperFactory { _, _ -> objectMapper }
            )
        RestAssuredMockMvc.mockMvc(mockMvc)
        RestAssuredMockMvc.basePath = BASE_PATH
    }

    companion object {
        const val BASE_PATH = "/"
    }
}
