package com.noctuai.standalone.service.service.license.offline

import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.standalone.service.exception.licensing.LicenseValidationException
import com.noctuai.standalone.service.exception.licensing.offline.OfflineLicenseExpiredException
import com.noctuai.standalone.service.exception.licensing.offline.OfflineLicenseTokenInvalidException
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.service.license.LicenseValidationFailureHandler
import io.mockk.MockKMatcherScope
import io.mockk.called
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OfflineLicenseServiceTest {
    private val analyticsLicenseService = mockk<AnalyticsLicenseService>(relaxed = true)
    private val licenseValidationFailureHandler = mockk<LicenseValidationFailureHandler>(relaxUnitFun = true)
    private val mockedLicenseToken = UUID.randomUUID().toString()

    private val MockKMatcherScope.offlineLicenseJWTParser
        get() = anyConstructed<OfflineLicenseJwtParser>()

    private fun getTested() = OfflineLicenseService(
        licenseToken = mockedLicenseToken,
        analyticsLicenseService = analyticsLicenseService,
        licenseValidationFailureHandler = licenseValidationFailureHandler
    )

    @BeforeEach
    fun setUp() {
        mockkConstructor(OfflineLicenseJwtParser::class)
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should correctly initialize license with proper license jwt`() {
        // Given
        val licenseDTO = prepareRandomLicenseDTO()
        every {
            offlineLicenseJWTParser.validateAndDecodeLicenseJWT(mockedLicenseToken)
        } returns LicenseTokenValidationResult.Valid(licenseDTO, null)
        val tested = getTested()

        // When
        tested.initializeLicense()

        // Then
        assertThat(tested.getLicenseExpireDateOrThrow()).isEqualTo(licenseDTO.expireDate)
        verify { analyticsLicenseService.assignAnalyticsLicenses(licenseDTO) }
        assertDoesNotThrow {
            tested.ensureLicenseStillValid()
        }
    }

    @Test
    fun `should correctly initialize license with proper license jwt and handle license expiration`() {
        // Given
        val licenseExpiryDuration = 3.seconds
        val licenseDTO = prepareRandomLicenseDTO(expireDate = OffsetDateTime.now() + licenseExpiryDuration)
        every {
            offlineLicenseJWTParser.validateAndDecodeLicenseJWT(mockedLicenseToken)
        } returns LicenseTokenValidationResult.Valid(licenseDTO, null)
        val tested = getTested()

        // When
        tested.initializeLicense()

        // Then
        await.atMost(licenseExpiryDuration * 1.1).untilCompleted {
            verify(exactly = 1) { licenseValidationFailureHandler.handleFailure() }
            assertThrows<LicenseValidationException> { tested.getLicenseExpireDateOrThrow() }
            assertThrows<LicenseValidationException> { tested.ensureLicenseStillValid() }
        }
    }

    @Test
    fun `should invoke license validation failure logic on initializing license using expired jwt token`() {
        every {
            offlineLicenseJWTParser.validateAndDecodeLicenseJWT(mockedLicenseToken)
        } returns LicenseTokenValidationResult.TokenExpired(Instant.now())
        val tested = getTested()

        // Expect
        assertThrows<OfflineLicenseExpiredException> { tested.initializeLicense() }

        verify(exactly = 1) { licenseValidationFailureHandler.handleFailure() }
        assertThrows<LicenseValidationException> { tested.getLicenseExpireDateOrThrow() }
        assertThrows<LicenseValidationException> { tested.ensureLicenseStillValid() }
        verify { analyticsLicenseService wasNot called }
    }

    @Test
    fun `should invoke license validation failure logic on initializing license with invalid license token`() {
        every {
            offlineLicenseJWTParser.validateAndDecodeLicenseJWT(mockedLicenseToken)
        } returns LicenseTokenValidationResult.ContentInvalid
        val tested = getTested()

        // Expect
        assertThrows<OfflineLicenseTokenInvalidException> { tested.initializeLicense() }

        verify(exactly = 1) { licenseValidationFailureHandler.handleFailure() }
        assertThrows<LicenseValidationException> { tested.getLicenseExpireDateOrThrow() }
        assertThrows<LicenseValidationException> { tested.ensureLicenseStillValid() }
        verify { analyticsLicenseService wasNot called }
    }
}
