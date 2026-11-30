package com.noctuai.integrationtest.user.authorization

import com.noctuai.auth.config.ApiSecurityProperties
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.testbase.SecuredIntegrationTest
import com.noctuai.integrationtest.util.apiKey
import com.noctuai.integrationtest.util.typedBody
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Extract
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.test.context.TestPropertySource
import java.util.UUID

@TestPropertySource(properties = ["test-application.mock-license-service=true"])
class ApiKeyAuthIntegrationTest(
    private val apiSecurityProperties: ApiSecurityProperties,
    fullIntegrationSetup: FullIntegrationSetup
) : SecuredIntegrationTest(fullIntegrationSetup) {

    @Test
    fun `should allow retrieving streams when valid api key is provided in request`() {
        // Given
        val apiKey = apiSecurityProperties.apiKeys.first().key
        val expectedStreamsResponse = emptyList<StreamResponse>()

        // When
        val streamsResponse = Given {
            contentType(ContentType.JSON)
            apiKey(apiKey)
        } When {
            get("/stream")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody<List<StreamResponse>>()
        }

        // Then
        assertThat(streamsResponse).isEqualTo(expectedStreamsResponse)
    }

    @Test
    fun `should return 401 when trying to retrieve streams when invalid api key is provided in request`() {
        // Given
        val invalidApiKey = UUID.randomUUID().toString()

        // Expect
        Given {
            contentType(ContentType.JSON)
            apiKey(invalidApiKey)
        } When {
            get("/stream")
        } Then {
            status(HttpStatus.UNAUTHORIZED)
        }
    }
}
