package com.noctuai.commons.validation.zone.roi

import com.noctuai.commons.types.Point
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import kotlin.math.abs

private const val PRECISION_DELTA = 0.0001

class AspectRatioValidator : ConstraintValidator<AspectRatioValid, List<Point>> {
    private val logger = KotlinLogging.logger { }

    override fun isValid(value: List<Point>?, context: ConstraintValidatorContext): Boolean {
        if (value.isNullOrEmpty()) return true
        return isAspectRatioValid(value)
    }

    private fun isAspectRatioValid(roiPoints: List<Point>): Boolean =
        if (roiPoints.size == 2) {
            val xDist = abs(roiPoints[0].x - roiPoints[1].x)
            val yDist = abs(roiPoints[0].y - roiPoints[1].y)
            // IBM formula for float compare
            xDist > 0.0 && yDist > 0.0 && abs(xDist / yDist - 1) < PRECISION_DELTA
        } else {
            logger.info { "Zone based on diagonal must have only 2 points defined" }
            false
        }
}
