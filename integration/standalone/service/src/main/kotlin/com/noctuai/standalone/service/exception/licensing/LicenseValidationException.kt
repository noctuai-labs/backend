package com.noctuai.standalone.service.exception.licensing

import com.noctuai.commons.exception.GenericException

open class LicenseValidationException(message: String) : GenericException(message)

class LicenseNotInitiatedException : LicenseValidationException("License is not yet initiated")
