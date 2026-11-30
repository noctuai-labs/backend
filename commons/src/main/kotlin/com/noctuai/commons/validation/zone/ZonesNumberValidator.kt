package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Zone
import com.noctuai.commons.validation.zone.utils.createConstraintViolationWithCustomMessage
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class ZonesNumberValidator : ConstraintValidator<ZonesNumberValid, List<Zone>> {

    private var maxZonesCount: Int = Int.MAX_VALUE

    override fun initialize(constraintAnnotation: ZonesNumberValid) {
        constraintAnnotation.maxZonesCount
            .takeIf { it > 0 }
            ?.let { maxZonesCount = it }
    }

    override fun isValid(value: List<Zone>?, context: ConstraintValidatorContext): Boolean = when (value) {
        null -> true
        else -> value.size <= maxZonesCount
    }.also { result ->
        if (!result) context.createConstraintViolationWithCustomMessage("There are up to $maxZonesCount zones allowed")
    }
}
