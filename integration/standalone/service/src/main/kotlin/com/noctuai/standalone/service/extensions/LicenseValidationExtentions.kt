package com.noctuai.standalone.service.extensions

import com.noctuai.standalone.service.exception.licensing.LicenseNotInitiatedException
import com.noctuai.standalone.service.exception.licensing.LicenseValidationException
import com.noctuai.standalone.service.exception.licensing.online.LicenseAlreadyInitializedException
import com.noctuai.standalone.service.exception.licensing.online.LicenseExpiredException
import com.noctuai.standalone.service.exception.licensing.online.LicenseNotFoundException
import com.noctuai.standalone.service.exception.licensing.online.LicensingGenericServerException
import com.noctuai.standalone.service.exception.licensing.online.LicensingRequestValidationException
import com.noctuai.standalone.service.exception.licensing.online.OnlineLicensingException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenExpiredException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenInvalidException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenRequestedTooEarlyException
import com.noctuai.standalone.service.service.license.state.LicenseValidationState
import com.noctuai.standalone.service.service.license.state.OfflineLicenseValidationState
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationFailureReason
import com.noctuai.standalone.service.service.license.state.OnlineLicenseValidationState

fun LicenseValidationState.Invalid.toValidationException() =
    when (this) {
        OnlineLicenseValidationState.NotYetInitiated -> LicenseNotInitiatedException()
        is OnlineLicenseValidationState.Invalid -> LicenseValidationException(validationFailureReason.name)
        is OfflineLicenseValidationState.Expired -> LicenseValidationException("Offline license expired on $expiredOn")
        OfflineLicenseValidationState.NotYetInitiated -> LicenseNotInitiatedException()
        OfflineLicenseValidationState.LicenseTokenInvalid ->
            LicenseValidationException("Provided offline license token is invalid")
    }

fun OnlineLicensingException.toOnlineLicenseValidationFailureReason() = when (this) {
    is LicenseAlreadyInitializedException -> OnlineLicenseValidationFailureReason.LICENSE_ASSIGNED_TO_DIFFERENT_INSTANCE
    is LicenseExpiredException -> OnlineLicenseValidationFailureReason.LICENSE_EXPIRED
    is LicenseNotFoundException -> OnlineLicenseValidationFailureReason.LICENSE_NOT_FOUND
    is LicensingRequestValidationException -> OnlineLicenseValidationFailureReason.REQUEST_VALIDATION_FAILURE
    is LicensingGenericServerException -> OnlineLicenseValidationFailureReason.LICENSING_SERVER_FAILURE
    is RefreshTokenExpiredException -> OnlineLicenseValidationFailureReason.REFRESH_TOKEN_EXPIRED
    is RefreshTokenInvalidException -> OnlineLicenseValidationFailureReason.REFRESH_TOKEN_INVALID
    is RefreshTokenRequestedTooEarlyException -> OnlineLicenseValidationFailureReason.REFRESH_TOKEN_REQUESTED_TOO_EARLY
}
