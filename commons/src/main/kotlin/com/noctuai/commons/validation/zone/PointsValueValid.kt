package com.noctuai.commons.validation.zone

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@MustBeDocumented
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [PointsValueValidator::class])
annotation class PointsValueValid(
    val message: String = "Values of zone points must be in range <0, 1>",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)
