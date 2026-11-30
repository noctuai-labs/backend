package com.noctuai.commons.dto.license

import java.time.OffsetDateTime

data class RefreshTokenDTO(
    val id: String,
    val licenseInfo: LicenseDTO,
    val issuedAt: OffsetDateTime,
    val expiresAt: OffsetDateTime,
    val refreshAllowedAfterDate: OffsetDateTime
)
