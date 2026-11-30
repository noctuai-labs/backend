package com.noctuai.auth.utils

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.auth0.jwt.exceptions.TokenExpiredException
import com.noctuai.auth.config.JwtProperties
import com.noctuai.commons.utils.plus
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component
import java.security.SignatureException
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

@Component
class JwtTokenUtil(private val jwtProperties: JwtProperties) {
    private val logger = KotlinLogging.logger { }

    fun generateJwtToken(userPrincipal: UserDetailsImpl): String =
        JWT
            .create()
            .withSubject(userPrincipal.username)
            .withClaim(MUST_CHANGE_PASSWORD_CLAIM, userPrincipal.mustChangePassword)
            .withClaim(ROLE_CLAIM, userPrincipal.role.name)
            .withIssuedAt(Instant.now())
            .withExpiresAt(Instant.now() + jwtProperties.expirationTimeMinutes.minutes)
            .sign(Algorithm.HMAC512(jwtProperties.secret))

    fun getSubjectFromJwtToken(token: String): String {
        val verifier = JWT.require(Algorithm.HMAC512(jwtProperties.secret)).build()
        return verifier.verify(token).subject
    }

    fun validateJwtToken(authToken: String?): Boolean {
        val verifier = JWT.require(Algorithm.HMAC512(jwtProperties.secret)).build()
        return runCatching {
            verifier.verify(authToken)
        }.onFailure {
            when (it) {
                is SignatureException -> logger.error { "Invalid JWT signature: ${it.message}" }
                is TokenExpiredException -> logger.error { "JWT token is expired: ${it.message}" }
                is JWTVerificationException -> logger.error { "JWT token is unsupported: ${it.message}" }
                is IllegalArgumentException -> logger.error { "JWT claims string is empty: ${it.message}" }
            }
        }.isSuccess
    }

    companion object {
        const val TOKEN_PREFIX = "Bearer "
        const val TOKEN_HEADER = "Authorization"

        const val MUST_CHANGE_PASSWORD_CLAIM = "mustChangePassword"
        const val ROLE_CLAIM = "role"
    }
}
