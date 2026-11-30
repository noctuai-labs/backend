package com.noctuai.commons.validation.zone.roi

import com.noctuai.commons.types.Point
import com.noctuai.commons.validation.zone.utils.createConstraintViolationWithCustomMessage
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class RoiPointsCountValidator : ConstraintValidator<RoiPointsCountValid, List<Point>> {

    private var pointsCount: Int? = null

    override fun initialize(constraintAnnotation: RoiPointsCountValid) {
        this.pointsCount = if (constraintAnnotation.pointsCount > 0) {
            constraintAnnotation.pointsCount
        } else {
            null
        }
    }
    override fun isValid(value: List<Point>?, context: ConstraintValidatorContext): Boolean {
        if (value.isNullOrEmpty()) return true
        if (this.pointsCount != null && value.size != this.pointsCount) {
            context.createConstraintViolationWithCustomMessage(
                "There should be exactly ${this.pointsCount} points defined per zone for provided analyticsType"
            )
            return false
        }
        return true
    }
}
