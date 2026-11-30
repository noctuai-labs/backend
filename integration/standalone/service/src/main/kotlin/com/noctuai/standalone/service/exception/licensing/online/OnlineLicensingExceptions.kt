package com.noctuai.standalone.service.exception.licensing.online

import com.noctuai.commons.exception.GenericException

sealed class OnlineLicensingException(
    message: String
) : GenericException(message)

sealed class OnlineLicensingNonRetryableException(
    message: String
) : OnlineLicensingException(message)

class LicensingGenericServerException(
    message: String
) : OnlineLicensingException(message)

class LicensingRequestValidationException(
    message: String
) : OnlineLicensingNonRetryableException(message)
