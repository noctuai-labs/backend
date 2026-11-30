package com.noctuai.integrationtest.license.offline

import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.user.UserRole
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.SecuredIntegrationTest
import com.noctuai.integrationtest.util.ExistingUsersFactory
import com.noctuai.integrationtest.util.extractingBody
import com.noctuai.integrationtest.util.jwtToken
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

private val licenseDTO = prepareRandomLicenseDTO()

@OfflineLicenseTest
class SuccessfulOfflineLicenseIT(
    fullIntegrationSetup: FullIntegrationSetup,
    private val existingUsersFactory: ExistingUsersFactory
) : SecuredIntegrationTest(fullIntegrationSetup) {

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    fun `should properly initiate offline license using JWT token read from environment on startup`() {
        // Given
        val expectedAvailableAnalyticsTypes = licenseDTO.assignedAnalytics
            .filter { it.count > 0 }
            .associate { AnalyticsType.valueOf(it.type) to it.count }
        val authJwtToken = existingUsersFactory.createAndLoginUser(UserRole.GUEST)

        // Expect
        Given {
            contentType(ContentType.JSON)
            jwtToken(authJwtToken)
        } When {
            get("/available-analytics")
        } Then {
            status(HttpStatus.OK)
            extractingBody<AvailableAnalyticsDTO> {
                assertThat(it.availableAnalyticsLicenses).isEqualTo(expectedAvailableAnalyticsTypes)
            }
        }
    }
}
