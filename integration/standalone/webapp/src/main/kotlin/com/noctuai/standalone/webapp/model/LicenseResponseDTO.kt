package com.noctuai.standalone.webapp.model

import java.time.OffsetDateTime

data class LicenseResponseDTO(
    val expirationDate: OffsetDateTime?,
    val lifetime: Boolean
)
