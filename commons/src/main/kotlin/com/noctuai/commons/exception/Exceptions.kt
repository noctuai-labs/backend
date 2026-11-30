package com.noctuai.commons.exception

import com.noctuai.commons.enums.AnalyticsType

abstract class GenericException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

class StreamNotFoundException(
    val streamId: String,
    message: String = "Stream with ID $streamId not found"
) : GenericException(message)

class StreamAlreadyExistsException(val streamId: String, message: String = "Stream already exists") :
    GenericException(message)

class UnsupportedVPAOperationException(message: String) : GenericException(message)

class UnsupportedAnalyticsOperationException(
    private val analyticsType: AnalyticsType,
    message: String = "This operation is not supported for provided analytics type $analyticsType"
) : GenericException(message)

class AnalyticsNotFoundException(
    val streamId: String,
    val analyticsType: AnalyticsType,
    message: String = "Analytics $analyticsType not found for stream with ID $streamId"
) : GenericException(message)

class AnalyticsSettingsNotFoundException(
    val streamId: String,
    val analyticsType: AnalyticsType,
    message: String = "Analytics settings not found for streamId $streamId and analytics type $analyticsType"
) : GenericException(message)

class NoAssociatedAnalyticsSettingsForStreamException(
    val streamId: String,
    message: String = "Given stream has no associated analyticsSettings $streamId"
) : GenericException(message)

class AnalyticsSettingsAlreadyExistsException(
    val streamId: String,
    val analyticsType: AnalyticsType,
    message: String = "Analytics settings already exists"
) : GenericException(message)

abstract class ValidationException(message: String = "Validation exception") :
    GenericException(message)

class MetadataNotFoundException(
    val streamId: String,
    val analyticsType: AnalyticsType,
    message: String = "Analytics $analyticsType metadata not found for stream with ID $streamId"
) : GenericException(message)

class LicenseNotInitializedException(message: String) : GenericException(message)

class AnalyticControlResponseTimeoutException(
    requestId: String,
    cause: Throwable? = null
) : GenericException("AnalyticControlResponse for request: $requestId timed out", cause)
