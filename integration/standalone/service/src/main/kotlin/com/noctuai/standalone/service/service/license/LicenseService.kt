package com.noctuai.standalone.service.service.license

import com.noctuai.standalone.service.exception.licensing.LicenseValidationException
import com.noctuai.standalone.service.extensions.toValidationException
import com.noctuai.standalone.service.service.license.state.LicenseValidationState
import java.time.OffsetDateTime

abstract class LicenseService {
    protected abstract val licenseValidationState: LicenseValidationState

    abstract fun initializeLicense()

    fun getLicenseExpireDateOrThrow(): OffsetDateTime? = when (val state = licenseValidationState) {
        is LicenseValidationState.Valid -> state.expireDateTime
        is LicenseValidationState.Invalid -> throw LicenseValidationException(
            "Cannot query expire date as license validation state is invalid"
        )
    }

    fun ensureLicenseStillValid() {
        when (val state = licenseValidationState) {
            is LicenseValidationState.Valid -> Unit
            is LicenseValidationState.Invalid -> throw state.toValidationException()
        }
    }
}
