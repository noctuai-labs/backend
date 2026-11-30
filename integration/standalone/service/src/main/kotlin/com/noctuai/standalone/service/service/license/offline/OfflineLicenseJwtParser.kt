package com.noctuai.standalone.service.service.license.offline

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.TokenExpiredException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.noctuai.commons.dto.license.LicenseDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Instant
import java.time.OffsetDateTime

private val defaultObjectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

class OfflineLicenseJwtParser(
    secret: String,
    private val objectMapper: ObjectMapper = defaultObjectMapper
) {
    private val logger = KotlinLogging.logger { }

    private val algorithm = Algorithm.HMAC512(secret)
    private val verifier = JWT.require(algorithm).build()

    fun validateAndDecodeLicenseJWT(token: String): LicenseTokenValidationResult = runCatching {
        val decodedToken = verifier.verify(token)
        val licenseFromToken = decodedToken
            .getClaim(LICENSE_CLAIM_NAME)
            .asString()
            .let { objectMapper.readValue<LicenseDTO>(it) }

        val licenseExpiresAt = licenseFromToken.expireDate
        when {
            licenseExpiresAt != null && licenseExpiresAt <= OffsetDateTime.now() ->
                LicenseTokenValidationResult.LicenseExpired(licenseExpiresAt)

            else -> LicenseTokenValidationResult.Valid(licenseFromToken, decodedToken.expiresAtAsInstant)
        }
    }.getOrElse {
        logger.warn(it) { "License offline token validation failed:" }
        when (it) {
            is TokenExpiredException -> LicenseTokenValidationResult.TokenExpired(it.expiredOn)
            else -> LicenseTokenValidationResult.ContentInvalid
        }
    }

    companion object {
        const val LICENSE_CLAIM_NAME = "license"
    }
}

sealed interface LicenseTokenValidationResult {
    data object ContentInvalid : LicenseTokenValidationResult
    data class LicenseExpired(val expiredOn: OffsetDateTime) : LicenseTokenValidationResult
    data class TokenExpired(val expiredOn: Instant) : LicenseTokenValidationResult
    data class Valid(val license: LicenseDTO, val tokenExpiresAt: Instant?) : LicenseTokenValidationResult
}
