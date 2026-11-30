package com.noctuai.standalone.service.service.license.online

import com.noctuai.commons.dto.license.ApplicationRefreshToken
import com.noctuai.commons.dto.license.request.LicenseInitializationRequestDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import com.noctuai.commons.utils.millisFromNow
import com.noctuai.commons.utils.runCatchingSuspend
import com.noctuai.standalone.service.client.LicenseServiceApi
import com.noctuai.standalone.service.exception.licensing.online.LicenseAlreadyInitializedException
import com.noctuai.standalone.service.exception.licensing.online.OnlineLicensingException
import com.noctuai.standalone.service.extensions.toOnlineLicenseValidationFailureReason
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.service.license.LicenseService
import com.noctuai.standalone.service.service.license.LicenseValidationFailureHandler
import com.noctuai.standalone.service.service.license.online.InstanceIdGenerator.generateInstanceId
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationFailureReason
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationFailureReason.INITIALIZING_FAILURE
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationFailureReason.REFRESHING_TOKEN_FAILURE
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationFailureReason.REFRESH_TOKEN_EXPIRED
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationState
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.Executors

@Service
@OnlineLicensingBean
class OnlineLicenseService(
    private val licenseDecryptionService: LicenseDecryptionService,
    private val analyticsLicenseService: AnalyticsLicenseService,
    private val licenseServiceApi: LicenseServiceApi,
    private val licenseValidationFailureHandler: LicenseValidationFailureHandler,
    @Value("\${application.licensing.online.license-key}") private val licenseKey: String
) : LicenseService() {
    private val logger = KotlinLogging.logger { }
    private val refreshTokenScope = createRefreshTokenScope()

    private val instanceId: UUID by lazy { generateInstanceId() }
    private var currentRefreshToken: ApplicationRefreshToken? = null

    override var licenseValidationState: OnlineLicenseValidationState = OnlineLicenseValidationState.NotYetInitiated

    override fun initializeLicense() {
        logger.info { "Initializing license with license key: $licenseKey" }
        val licenseInitializationRequestDTO = LicenseInitializationRequestDTO(
            instanceId = instanceId.toString(),
            licenseKey = licenseKey
        )

        runCatching {
            val refreshTokenResponse = licenseServiceApi.initializeLicense(licenseInitializationRequestDTO)
            refreshTokenResponse.toDecryptedRefreshToken().let { token ->
                currentRefreshToken = token
                refreshTokenScope.launch { scheduleTokenRefreshment(token) }
                analyticsLicenseService.assignAnalyticsLicenses(token.decryptedRefreshToken.licenseInfo)
                updateLicenseValidationStateOnNewToken(token)
            }
        }.onFailure { exception ->
            updateValidationStateOnFailure(exception = exception, fallbackReason = INITIALIZING_FAILURE)
            if (exception !is LicenseAlreadyInitializedException) {
                licenseValidationFailureHandler.handleFailure()
            }
        }.getOrThrow()
    }

    @Suppress("BlockingMethodInNonBlockingContext")
    private suspend fun scheduleTokenRefreshment(initialToken: ApplicationRefreshToken) {
        var currentToken = initialToken
        flow {
            while (true) {
                emit(currentToken)
                delay(currentToken.decryptedRefreshToken.refreshAllowedAfterDate.millisFromNow())
                logger.info { "Retrieving new refresh token from license server before application expiration" }
                val newToken = refreshTokenHandlingFailures(currentToken)
                currentRefreshToken = newToken
                currentToken = newToken
                updateLicenseValidationStateOnNewToken(newToken)
            }
        }.collectLatest { token ->
            delay(token.decryptedRefreshToken.expiresAt.millisFromNow())
            licenseValidationState = OnlineLicenseValidationState.Invalid(REFRESH_TOKEN_EXPIRED)
            logger.info { "Token is expired - handling as license validation failed" }
            licenseValidationFailureHandler.handleFailure()
        }
    }

    private fun refreshTokenHandlingFailures(currentToken: ApplicationRefreshToken) =
        runCatchingSuspend {
            licenseServiceApi.getRefreshToken(
                refreshTokenRequest = currentToken.encryptedRefreshTokenPayload,
                retryAllowedUntil = currentToken.decryptedRefreshToken.expiresAt
            ).toDecryptedRefreshToken()
        }.onFailure {
            logger.error(it) { "Handling failure while refreshing license token:" }
            updateValidationStateOnFailure(exception = it, fallbackReason = REFRESHING_TOKEN_FAILURE)
            licenseValidationFailureHandler.handleFailure()
        }.getOrThrow()

    private fun RefreshTokenApiDTO.toDecryptedRefreshToken() = ApplicationRefreshToken(
        decryptedRefreshToken = licenseDecryptionService.decryptRefreshToken(this),
        encryptedRefreshTokenPayload = this
    )

    private fun updateLicenseValidationStateOnNewToken(token: ApplicationRefreshToken) {
        licenseValidationState = OnlineLicenseValidationState.Valid(
            expireDateTime = token.decryptedRefreshToken.licenseInfo.expireDate
        )
    }

    private fun updateValidationStateOnFailure(
        exception: Throwable,
        fallbackReason: OnlineLicenseValidationFailureReason
    ) {
        val failureReason = when (exception) {
            is OnlineLicensingException -> exception.toOnlineLicenseValidationFailureReason()
            else -> fallbackReason
        }
        licenseValidationState = OnlineLicenseValidationState.Invalid(failureReason)
    }

    private fun createRefreshTokenScope(): CoroutineScope {
        val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
            logger.error(throwable) { "Unhandled exception within RefreshTokenScope: $throwable" }
        }
        val coroutineName = CoroutineName("RefreshTokenScope")
        return CoroutineScope(dispatcher + exceptionHandler + coroutineName)
    }

    @PreDestroy
    private fun cleanUp() {
        refreshTokenScope.cancel()
    }
}
