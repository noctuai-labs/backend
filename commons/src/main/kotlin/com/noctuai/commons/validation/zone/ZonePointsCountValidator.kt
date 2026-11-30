package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Zone
import com.noctuai.commons.validation.zone.utils.createConstraintViolationWithCustomMessage
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class ZonePointsCountValidator : ConstraintValidator<ZonePointsCountValid, List<Zone>> {

    private var maximumZonePoints: Int? = null

    private var minimumZonePoints: Int? = null

    override fun initialize(constraintAnnotation: ZonePointsCountValid) {
        this.maximumZonePoints = if (constraintAnnotation.zoneMaximumPointCount > 0) {
            constraintAnnotation.zoneMaximumPointCount
        } else {
            null
        }

        this.minimumZonePoints = if (constraintAnnotation.zoneMinimumPointCount > 0) {
            constraintAnnotation.zoneMinimumPointCount
        } else {
            null
        }
    }

    override fun isValid(value: List<Zone>?, context: ConstraintValidatorContext): Boolean {
        if (value.isNullOrEmpty()) return true
        if (!isPointCountWithinRange(value)) {
            context.createConstraintViolationWithCustomMessage(
                "Point number defining zone is not within range [max: $maximumZonePoints min: $minimumZonePoints]"
            )
            return false
        }
        return true
    }

    private fun isPointCountWithinRange(zones: List<Zone>): Boolean =
        zones.all { zone ->
            maximumZonePoints?.let { zone.points.size <= it } ?: true &&
                minimumZonePoints?.let { zone.points.size >= it } ?: true
        }
}
