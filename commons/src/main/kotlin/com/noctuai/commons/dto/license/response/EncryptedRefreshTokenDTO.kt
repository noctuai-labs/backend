package com.noctuai.commons.dto.license.response

data class EncryptedRefreshTokenDTO(
    val refreshToken: String,
    val encryptedSymmetricKey: String,
    val initializationVector: String
)

data class EncryptedApplicationIdDTO(
    val encryptedAppId: String,
    val initializationVector: String
)
