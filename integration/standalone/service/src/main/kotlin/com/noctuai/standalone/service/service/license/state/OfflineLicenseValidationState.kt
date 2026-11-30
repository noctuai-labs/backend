package com.noctuai.standalone.service.service.license.state

import java.time.Instant
import java.time.OffsetDateTime

sealed interface OfflineLicenseValidationState : LicenseValidationState {
    data object NotYetInitiated : OfflineLicenseValidationState, LicenseValidationState.Invalid()
    data class Expired(val expiredOn: Instant) : OfflineLicenseValidationState, LicenseValidationState.Invalid()
    data object LicenseTokenInvalid : OfflineLicenseValidationState, LicenseValidationState.Invalid()

    class Valid(
        expireDateTime: OffsetDateTime?
    ) : OfflineLicenseValidationState, LicenseValidationState.Valid(expireDateTime)
}
