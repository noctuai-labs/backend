package com.noctuai.auth.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

private const val MIN_PASSWORD_LENGTH = 8

class PasswordRequirementsValidator : ConstraintValidator<PasswordRequirementsValid, String> {

    override fun isValid(password: String, context: ConstraintValidatorContext?): Boolean =
        password.length >= MIN_PASSWORD_LENGTH &&
            password.any { it.isUpperCase() } &&
            password.any { it.isLowerCase() } &&
            password.any { it.isDigit() }
}
