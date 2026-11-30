package com.noctuai.commons.validation.zone.utils

import jakarta.validation.ConstraintValidatorContext

fun ConstraintValidatorContext.createConstraintViolationWithCustomMessage(message: String): ConstraintValidatorContext {
    disableDefaultConstraintViolation()
    return buildConstraintViolationWithTemplate(message).addConstraintViolation()
}
