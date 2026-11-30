package com.noctuai.integrationtest.starter

import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer

private const val POSTGRES_VERSION = "15.2"

interface PostgreSQLStarter {
    companion object {
        private val postgreSQLContainer = PostgreSQLContainer("postgres:$POSTGRES_VERSION")
            .apply { start() }

        @DynamicPropertySource
        @JvmStatic
        fun datasourceProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgreSQLContainer.jdbcUrl }
            registry.add("spring.datasource.username") { postgreSQLContainer.username }
            registry.add("spring.datasource.password") { postgreSQLContainer.password }
            registry.add("spring.flyway.url") { postgreSQLContainer.jdbcUrl }
            registry.add("spring.flyway.user") { postgreSQLContainer.username }
            registry.add("spring.flyway.password") { postgreSQLContainer.password }
        }
    }
}
