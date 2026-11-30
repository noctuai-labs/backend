package com.noctuai.standalone.service.exception.licensing.online

class LicenseAlreadyInitializedException(
    message: String
) : OnlineLicensingNonRetryableException(message)

class LicenseExpiredException(message: String = "License expired") : OnlineLicensingNonRetryableException(message)

class LicenseNotFoundException(
    message: String
) : OnlineLicensingNonRetryableException(message)
