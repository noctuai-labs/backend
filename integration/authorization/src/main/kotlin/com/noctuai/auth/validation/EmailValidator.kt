package com.noctuai.auth.validation

import com.noctuai.auth.exceptions.EmailValidationException
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class EmailValidator : ConstraintValidator<EmailValid, String> {

    override fun isValid(email: String?, context: ConstraintValidatorContext?): Boolean {
        if (email == null || !EMAIL_REGEX.matches(email)) {
            throw EmailValidationException()
        }
        return true
    }

    companion object {
        private val EMAIL_REGEX = "^(.+)@(.+)\$".toRegex()
    }
}
