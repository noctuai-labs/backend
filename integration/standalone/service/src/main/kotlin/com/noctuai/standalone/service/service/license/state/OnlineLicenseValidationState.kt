package com.noctuai.standalone.service.service.license.state

import java.time.OffsetDateTime

sealed interface OnlineLicenseValidationState : LicenseValidationState {
    data object NotYetInitiated : OnlineLicenseValidationState, LicenseValidationState.Invalid()

    class Valid(
        expireDateTime: OffsetDateTime?
    ) : OnlineLicenseValidationState, LicenseValidationState.Valid(expireDateTime)

    class Invalid(
        val validationFailureReason: OnlineLicenseValidationFailureReason
    ) : OnlineLicenseValidationState, LicenseValidationState.Invalid()
}

enum class OnlineLicenseValidationFailureReason {
    INITIALIZING_FAILURE,
    LICENSE_EXPIRED,
    LICENSING_SERVER_FAILURE,
    LICENSE_NOT_FOUND,
    LICENSE_ASSIGNED_TO_DIFFERENT_INSTANCE,
    REFRESHING_TOKEN_FAILURE,
    REFRESH_TOKEN_EXPIRED,
    REFRESH_TOKEN_INVALID,
    REFRESH_TOKEN_REQUESTED_TOO_EARLY,
    REQUEST_VALIDATION_FAILURE
}
