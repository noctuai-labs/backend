package com.noctuai.commons.validation.zone

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@MustBeDocumented
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ZonePointsCountValidator::class])
annotation class ZonePointsCountValid(
    val message: String = "Invalid zone points number",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
    val zoneMaximumPointCount: Int = -1,
    val zoneMinimumPointCount: Int = -1
)
