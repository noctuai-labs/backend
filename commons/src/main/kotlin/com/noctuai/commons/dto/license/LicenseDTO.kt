package com.noctuai.commons.dto.license

import java.time.OffsetDateTime

data class LicenseDTO(
    val assignedAnalytics: List<AnalyticsLicenseDTO>,
    val client: ClientDTO,
    val expireDate: OffsetDateTime?
)

data class AnalyticsLicenseDTO(
    val id: String,
    val type: String,
    val count: Int
)

data class ClientDTO(
    val id: String,
    val name: String
)
