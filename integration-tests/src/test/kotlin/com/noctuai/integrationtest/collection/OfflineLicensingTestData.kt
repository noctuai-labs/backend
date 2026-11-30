package com.noctuai.integrationtest.collection

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.standalone.service.service.license.offline.OfflineLicenseJwtParser
import org.springframework.test.context.DynamicPropertyRegistry
import java.util.UUID

private const val COPIED_OFFLINE_LICENSE_JWT_SECRET =
    "29eff33bb8cf84b2fb61b82a6605fab76d3715a0b29b2c636d73bba10b2a54c07987f4d3a9ecc44d957813a97c29e2d476d0047bad2c119d20e1899c3a120d6a"

private val algorithm = Algorithm.HMAC512(COPIED_OFFLINE_LICENSE_JWT_SECRET)
private val objectMapper = jacksonObjectMapper()
    .registerModule(JavaTimeModule())
    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

fun createValidLicenseTokenJWTWithoutExpiry(licenseDTO: LicenseDTO): String =
    JWT.create()
        .withJWTId(UUID.randomUUID().toString())
        .withClaim(OfflineLicenseJwtParser.LICENSE_CLAIM_NAME, objectMapper.writeValueAsString(licenseDTO))
        .sign(algorithm)

fun DynamicPropertyRegistry.registerLicenseTokenProperty(licenseDTO: LicenseDTO) {
    add("application.licensing.offline.license-token") {
        createValidLicenseTokenJWTWithoutExpiry(licenseDTO)
    }
}
