package com.noctuai.commons.dto.license.response

data class RefreshTokenApiDTO(
    val encryptedRefreshToken: EncryptedRefreshTokenDTO,
    val encryptedAppId: EncryptedApplicationIdDTO
)
