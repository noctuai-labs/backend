package com.noctuai.standalone.service.service.license.state

import java.time.OffsetDateTime

sealed interface LicenseValidationState {
    sealed class Invalid : LicenseValidationState
    sealed class Valid(val expireDateTime: OffsetDateTime?) : LicenseValidationState
}
