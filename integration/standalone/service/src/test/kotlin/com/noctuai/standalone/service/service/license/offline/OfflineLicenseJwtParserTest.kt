package com.noctuai.standalone.service.service.license.offline

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.dto.license.ClientDTO
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.ignoringTimeOffsets
import com.noctuai.commons.utils.minus
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.withEquals
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.time.Instant
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OfflineLicenseJwtParserTest {
    private val secret = UUID.randomUUID().toString()
    private val tested = OfflineLicenseJwtParser(secret)
    private val objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())
    private val algorithm = Algorithm.HMAC512(secret)

    @Test
    fun `should return token expired result on expired jwt token`() {
        // Given
        val licenseDTO = createRandomLicenseDTO(expireDate = OffsetDateTime.now() + 10.days)
        val instantFromPast = Instant.now() - 1.seconds
        val expiredToken = createLicenseJWT(licenseDTO, instantFromPast)

        // When
        val result = tested.validateAndDecodeLicenseJWT(expiredToken)

        // Then
        assertThat(result)
            .usingRecursiveComparison()
            .withEquals<Instant> { a, b ->
                a.truncatedTo(ChronoUnit.SECONDS) == b.truncatedTo(ChronoUnit.SECONDS)
            }.isEqualTo(LicenseTokenValidationResult.TokenExpired(instantFromPast))
    }

    @Test
    fun `should return token content invalid result for jwt token with wrong signature`() {
        // Given
        val licenseDTO = createRandomLicenseDTO(expireDate = OffsetDateTime.now() + 10.days)
        val invalidAlgorithm = Algorithm.HMAC512(UUID.randomUUID().toString())
        val expiredToken = createLicenseJWT(licenseDTO, signatureAlgorithm = invalidAlgorithm)

        // When
        val result = tested.validateAndDecodeLicenseJWT(expiredToken)

        // Then
        assertThat(result).isEqualTo(LicenseTokenValidationResult.ContentInvalid)
    }

    @Test
    fun `should return token content invalid result for jwt token without license claim`() {
        // Given
        val licenseDTO = createRandomLicenseDTO(expireDate = OffsetDateTime.now() + 10.days)
        val tokenWithoutLicenseClaim = JWT.create()
            .withClaim("invalidLicenseClaim", objectMapper.writeValueAsString(licenseDTO))
            .sign(algorithm)

        // When
        val result = tested.validateAndDecodeLicenseJWT(tokenWithoutLicenseClaim)

        // Then
        assertThat(result).isEqualTo(LicenseTokenValidationResult.ContentInvalid)
    }

    @Test
    fun `should return token content invalid result for jwt token with malformed license claim payload`() {
        // Given
        val licenseDTO = createRandomLicenseDTO(expireDate = OffsetDateTime.now() + 10.days)
        val malformedLicensePayload = objectMapper.valueToTree<ObjectNode>(licenseDTO)
            .apply { remove(LicenseDTO::client.name) }
            .toString()

        val tokenWithMalformedLicensePayload = JWT.create()
            .withClaim(OfflineLicenseJwtParser.LICENSE_CLAIM_NAME, malformedLicensePayload)
            .sign(algorithm)

        // When
        val result = tested.validateAndDecodeLicenseJWT(tokenWithMalformedLicensePayload)

        // Then
        assertThat(result).isEqualTo(LicenseTokenValidationResult.ContentInvalid)
    }

    @Test
    fun `should return license and token expiration time on valid jwt license token`() {
        // Given
        val licenseExpirationTime = OffsetDateTime.now() + 2.days
        val licenseDTO = createRandomLicenseDTO(expireDate = licenseExpirationTime)
        val tokenExpirationTime = Instant.now() + Random.nextLong(100_000).seconds
        val licenseJwtToken = createLicenseJWT(licenseDTO, tokenExpirationTime)

        // When
        val result = tested.validateAndDecodeLicenseJWT(licenseJwtToken)

        // Then
        val (decodedLicense, tokenExpiresAt) = result as LicenseTokenValidationResult.Valid
        assertThat(decodedLicense)
            .usingRecursiveComparison()
            .ignoringTimeOffsets()
            .isEqualTo(licenseDTO)

        assertThat(tokenExpiresAt?.truncatedTo(ChronoUnit.SECONDS))
            .isEqualTo(tokenExpirationTime.truncatedTo(ChronoUnit.SECONDS))
    }

    private fun createLicenseJWT(
        licenseDTO: LicenseDTO,
        tokenExpiresAt: Instant = Instant.now(),
        signatureAlgorithm: Algorithm = algorithm
    ): String = JWT.create()
        .withClaim(OfflineLicenseJwtParser.LICENSE_CLAIM_NAME, objectMapper.writeValueAsString(licenseDTO))
        .withExpiresAt(tokenExpiresAt)
        .sign(signatureAlgorithm)
}

private fun createRandomLicenseDTO(expireDate: OffsetDateTime?) = LicenseDTO(
    assignedAnalytics = AnalyticsType.entries.map {
        AnalyticsLicenseDTO(
            id = UUID.randomUUID().toString(),
            type = it.name,
            count = Random.nextInt(0, 10)
        )
    },
    client = ClientDTO(
        id = UUID.randomUUID().toString(),
        name = RandomStringUtils.randomAlphabetic(10)
    ),
    expireDate = expireDate
)
