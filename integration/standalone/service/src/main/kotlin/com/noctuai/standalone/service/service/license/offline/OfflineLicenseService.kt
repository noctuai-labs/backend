package com.noctuai.standalone.service.service.license.offline

import com.noctuai.commons.utils.millisFromNow
import com.noctuai.standalone.service.exception.licensing.offline.OfflineLicenseExpiredException
import com.noctuai.standalone.service.exception.licensing.offline.OfflineLicenseTokenInvalidException
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.service.license.LicenseService
import com.noctuai.standalone.service.service.license.LicenseValidationFailureHandler
import com.noctuai.standalone.service.service.license.state.OfflineLicenseValidationState
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.concurrent.Executors

private const val SECRET =
    "29eff33bb8cf84b2fb61b82a6605fab76d3715a0b29b2c636d73bba10b2a54c07987f4d3a9ecc44d957813a97c29e2d476d0047bad2c119d20e1899c3a120d6a"

@Service
@OfflineLicensingBean
class OfflineLicenseService(
    @Value("\${application.licensing.offline.license-token}") private val licenseToken: String,
    private val analyticsLicenseService: AnalyticsLicenseService,
    private val licenseValidationFailureHandler: LicenseValidationFailureHandler
) : LicenseService() {
    private val logger = KotlinLogging.logger { }
    private val jwtParser = OfflineLicenseJwtParser(SECRET)

    override var licenseValidationState: OfflineLicenseValidationState = OfflineLicenseValidationState.NotYetInitiated

    private val licenseExpirationScope = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        .let { CoroutineScope(it + CoroutineName("OfflineLicenseExpirationScope")) }

    override fun initializeLicense() {
        val validationResult = jwtParser.validateAndDecodeLicenseJWT(licenseToken)
        licenseValidationState = validationResult.toOfflineLicenseValidationState()

        if (licenseValidationState !is OfflineLicenseValidationState.Valid) {
            licenseValidationFailureHandler.handleFailure()
        }
        val (decodedLicense, tokenExpiresAt) = validationResult.ensureValidOrThrow()

        analyticsLicenseService.assignAnalyticsLicenses(decodedLicense)
        licenseExpirationScope.launch {
            val expirationTime = minOf(
                decodedLicense.expireDate?.toInstant() ?: Instant.MAX,
                tokenExpiresAt ?: Instant.MAX
            )
            scheduleLicenseExpiration(expirationTime)
        }
    }

    private fun LicenseTokenValidationResult.ensureValidOrThrow(): LicenseTokenValidationResult.Valid = when (this) {
        LicenseTokenValidationResult.ContentInvalid -> throw OfflineLicenseTokenInvalidException()
        is LicenseTokenValidationResult.TokenExpired -> throw OfflineLicenseExpiredException(expiredOn)
        is LicenseTokenValidationResult.LicenseExpired -> throw OfflineLicenseExpiredException(expiredOn.toInstant())
        is LicenseTokenValidationResult.Valid -> this
    }

    private fun LicenseTokenValidationResult.toOfflineLicenseValidationState() =
        when (this) {
            LicenseTokenValidationResult.ContentInvalid -> OfflineLicenseValidationState.LicenseTokenInvalid
            is LicenseTokenValidationResult.TokenExpired -> OfflineLicenseValidationState.Expired(expiredOn)
            is LicenseTokenValidationResult.Valid -> OfflineLicenseValidationState.Valid(license.expireDate)
            is LicenseTokenValidationResult.LicenseExpired -> OfflineLicenseValidationState.Expired(expiredOn.toInstant())
        }

    private suspend fun scheduleLicenseExpiration(expirationTime: Instant) {
        if (expirationTime == Instant.MAX) {
            logger.info { "Lifetime offline license provided, skipping expiration scheduling" }
            return
        }
        logger.debug { "Scheduling offline license expiration to $expirationTime" }
        delay(expirationTime.millisFromNow())
        logger.error { "Offline license has expired, disabling all analytics" }
        licenseValidationState = OfflineLicenseValidationState.Expired(expirationTime)
        licenseValidationFailureHandler.handleFailure()
    }

    @PreDestroy
    private fun cleanUp() {
        licenseExpirationScope.cancel()
    }
}
