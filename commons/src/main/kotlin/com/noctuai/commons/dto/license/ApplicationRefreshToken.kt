package com.noctuai.commons.dto.license

import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO

data class ApplicationRefreshToken(
    val decryptedRefreshToken: RefreshTokenDTO,
    val encryptedRefreshTokenPayload: RefreshTokenApiDTO
)
