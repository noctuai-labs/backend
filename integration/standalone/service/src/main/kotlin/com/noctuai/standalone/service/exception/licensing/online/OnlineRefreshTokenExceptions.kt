package com.noctuai.standalone.service.exception.licensing.online

class RefreshTokenExpiredException(
    message: String
) : OnlineLicensingNonRetryableException(message)

class RefreshTokenRequestedTooEarlyException(
    message: String
) : OnlineLicensingException(message)

class RefreshTokenInvalidException(
    message: String
) : OnlineLicensingNonRetryableException(message)
