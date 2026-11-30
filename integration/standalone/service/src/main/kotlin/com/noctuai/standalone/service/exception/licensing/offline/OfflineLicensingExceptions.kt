package com.noctuai.standalone.service.exception.licensing.offline

import com.noctuai.commons.exception.GenericException
import java.time.Instant

abstract class OfflineLicenseValidationException(message: String) : GenericException(message)

class OfflineLicenseExpiredException(expiredOn: Instant) :
    OfflineLicenseValidationException("Offline license token expired on $expiredOn")

class OfflineLicenseTokenInvalidException :
    OfflineLicenseValidationException("Provided offline license token is invalid")
