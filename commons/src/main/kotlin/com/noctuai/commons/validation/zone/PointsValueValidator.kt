package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class PointsValueValidator : ConstraintValidator<PointsValueValid, List<Point>> {

    override fun isValid(value: List<Point>, context: ConstraintValidatorContext?): Boolean =
        value.all { point -> point.isInAllowedRange() }

    private fun Point.isInAllowedRange() = x in 0.0..1.0 && y in 0.0..1.0
}
