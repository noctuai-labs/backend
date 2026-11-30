package com.noctuai.standalone.service.service.license.online

import com.noctuai.commons.dto.license.request.LicenseInitializationRequestDTO
import com.noctuai.commons.utils.atLeast
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.standalone.service.client.LicenseServiceApi
import com.noctuai.standalone.service.exception.licensing.online.LicenseAlreadyInitializedException
import com.noctuai.standalone.service.exception.licensing.online.LicensingGenericServerException
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.service.license.LicenseValidationFailureHandler
import com.noctuai.standalone.service.utils.TEST_LICENSE_KEY
import com.noctuai.standalone.service.utils.prepareExpectedDecryptedToken
import com.noctuai.standalone.service.utils.prepareSampleRefreshToken
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import org.awaitility.kotlin.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class OnlineLicenseServiceTest {
    private val licenseDecryptionService: LicenseDecryptionService = mockk()
    private val analyticsLicenseService: AnalyticsLicenseService = mockk()
    private val licenseServiceApi: LicenseServiceApi = mockk()
    private val licenseValidationFailureHandler: LicenseValidationFailureHandler = mockk(relaxUnitFun = true)

    private fun initiateTestedService() = OnlineLicenseService(
        licenseDecryptionService = licenseDecryptionService,
        analyticsLicenseService = analyticsLicenseService,
        licenseServiceApi = licenseServiceApi,
        licenseValidationFailureHandler = licenseValidationFailureHandler,
        licenseKey = TEST_LICENSE_KEY
    )

    @BeforeEach
    fun setUp() {
        mockkObject(InstanceIdGenerator)
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should correctly initialize license with proper licenseKey`() {
        // Given
        val instanceId = UUID.randomUUID()
        every { InstanceIdGenerator.generateInstanceId() } returns instanceId
        val licenseExpireDateTime = OffsetDateTime.now() + Random.nextInt(10, 20).minutes
        val licenseInitializationRequest = LicenseInitializationRequestDTO(
            instanceId = instanceId.toString(),
            licenseKey = TEST_LICENSE_KEY
        )
        val sampleEncryptedToken = prepareSampleRefreshToken()
        val sampleDecryptedToken = prepareExpectedDecryptedToken(licenseExpireDateTime)
        every {
            licenseServiceApi.initializeLicense(licenseInitializationRequest)
        } returns sampleEncryptedToken

        every {
            licenseDecryptionService.decryptRefreshToken(sampleEncryptedToken)
        } returns sampleDecryptedToken
        justRun { analyticsLicenseService.assignAnalyticsLicenses(sampleDecryptedToken.licenseInfo) }
        val tested = initiateTestedService()

        // When
        tested.initializeLicense()

        // Then
        verify(exactly = 1) { analyticsLicenseService.assignAnalyticsLicenses(sampleDecryptedToken.licenseInfo) }
        assertEquals(sampleDecryptedToken.licenseInfo.expireDate, tested.getLicenseExpireDateOrThrow())
    }

    @Test
    fun `should correctly initialize license with proper licenseKey and then execute scheduled token refreshment`() {
        // Given
        val instanceId = UUID.randomUUID()
        every { InstanceIdGenerator.generateInstanceId() } returns instanceId
        val licenseInitializationRequest = LicenseInitializationRequestDTO(
            instanceId = instanceId.toString(),
            licenseKey = TEST_LICENSE_KEY
        )
        val sampleEncryptedToken = prepareSampleRefreshToken()
        val sampleEncryptedRefreshedToken = prepareSampleRefreshToken(refreshToken = "TestToken")
        val refreshAllowedAfter = 5.seconds
        val initialLicenseExpireDateTime = OffsetDateTime.now() + Random.nextInt(10, 20).minutes
        val licenseExpireDateTimeAfterRefresh = initialLicenseExpireDateTime + 10.minutes
        val sampleDecryptedToken = prepareExpectedDecryptedToken(
            licenseExpireDateTime = initialLicenseExpireDateTime,
            tokenExpireDate = OffsetDateTime.now().minusMinutes(1),
            refreshAllowedAfter = OffsetDateTime.now() + refreshAllowedAfter
        )
        val sampleDecryptedRefreshedToken = prepareExpectedDecryptedToken(
            licenseExpireDateTime = licenseExpireDateTimeAfterRefresh
        )
        every {
            licenseServiceApi.initializeLicense(licenseInitializationRequest)
        } returns sampleEncryptedToken

        every {
            licenseServiceApi.getRefreshToken(sampleEncryptedToken, sampleDecryptedToken.expiresAt)
        } returns sampleEncryptedRefreshedToken

        every {
            licenseDecryptionService.decryptRefreshToken(sampleEncryptedToken)
        } returns sampleDecryptedToken

        every {
            licenseDecryptionService.decryptRefreshToken(sampleEncryptedRefreshedToken)
        } returns sampleDecryptedRefreshedToken

        justRun { analyticsLicenseService.assignAnalyticsLicenses(sampleDecryptedToken.licenseInfo) }

        // When
        val tested = initiateTestedService()
        tested.initializeLicense()

        // Then
        await.atLeast(refreshAllowedAfter - 1.seconds)
            .atMost(refreshAllowedAfter + 1.seconds)
            .untilCompleted {
                assertEquals(
                    sampleDecryptedRefreshedToken.licenseInfo.expireDate,
                    tested.getLicenseExpireDateOrThrow()
                )
            }

        verify(exactly = 1) { licenseServiceApi.getRefreshToken(any(), any()) }
        verify(exactly = 1) { analyticsLicenseService.assignAnalyticsLicenses(sampleDecryptedToken.licenseInfo) }
    }

    @Test
    fun `should invoke license validation failure logic on unsuccessful initialization request`() {
        // Given
        every {
            licenseServiceApi.initializeLicense(any())
        } throws LicensingGenericServerException("Server exception")

        // When
        assertThrows<LicensingGenericServerException> {
            initiateTestedService().initializeLicense()
        }

        // Then
        verify(exactly = 1) { licenseValidationFailureHandler.handleFailure() }
    }

    @Test
    fun `should not invoke license validation failure logic on license already initialized exception`() {
        // Given
        every {
            licenseServiceApi.initializeLicense(any())
        } throws LicenseAlreadyInitializedException("Server exception")

        // When
        assertThrows<LicenseAlreadyInitializedException> {
            initiateTestedService().initializeLicense()
        }

        // Then
        verify(exactly = 0) { licenseValidationFailureHandler.handleFailure() }
    }
}
