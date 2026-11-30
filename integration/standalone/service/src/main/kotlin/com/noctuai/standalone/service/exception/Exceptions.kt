package com.noctuai.standalone.service.exception

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.GenericException
import java.util.UUID

private val URL_CREDENTIALS_REGEX = Regex("""(?<=//).*?@""")

class MissingFieldException(
    fieldName: String
) : GenericException(message = "Value of field: $fieldName should not be null")

class InvalidRTSPStreamException(
    streamUrl: String
) : GenericException(
    message = "Unable to verify connection to stream: ${removeCredentialsFromUrl(streamUrl)}. Url or login/password may be incorrect"
)

abstract class NonRetryableException(
    message: String,
    cause: Throwable? = null
) : GenericException(message, cause)

class AnalyticsLicenseLimitExceeded(
    analyticsType: AnalyticsType
) : GenericException(message = "This license does not allow to activate any more analytics of type: $analyticsType")

class AnalyticsLicenseNotFound(
    analyticsType: AnalyticsType
) : GenericException(message = "No license found for analytics of type: $analyticsType")

class RtspStreamerClientException(
    message: String,
    cause: Throwable? = null
) : NonRetryableException(message, cause)

class NonUniqueResourceException(
    message: String,
    cause: Throwable? = null
) : GenericException(message, cause)

class StreamTagNotFoundException(
    val tagId: UUID,
    message: String = "Stream tag with ID $tagId not found"
) : GenericException(message)

private fun removeCredentialsFromUrl(url: String) = url.replaceFirst(URL_CREDENTIALS_REGEX, "")
