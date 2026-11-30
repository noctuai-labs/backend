package com.noctuai.standalone.service.service.license.online

import com.fasterxml.jackson.databind.ObjectMapper
import com.noctuai.standalone.service.utils.TEST_PUBLIC_KEY
import com.noctuai.standalone.service.utils.prepareExpectedDecryptedToken
import com.noctuai.standalone.service.utils.prepareSampleRefreshToken
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime

class LicenseDecryptionServiceTest {
    private val objectMapper: ObjectMapper = ObjectMapper().findAndRegisterModules()
    private val tested: LicenseDecryptionService = LicenseDecryptionService(
        objectMapper = objectMapper,
        publicDecryptionKey = TEST_PUBLIC_KEY
    )

    @Test
    fun `should decrypt refresh token`() {
        // Given
        val testRefreshToken = prepareSampleRefreshToken()

        // When
        val result = tested.decryptRefreshToken(testRefreshToken)

        // Then
        assertEquals(
            prepareExpectedDecryptedToken(
                tokenExpireDate = OffsetDateTime.parse("2023-02-07T15:13:08.907028900Z"),
                refreshAllowedAfter = OffsetDateTime.parse("2023-02-07T15:12:08.907028900Z")
            ),
            result
        )
    }
}
