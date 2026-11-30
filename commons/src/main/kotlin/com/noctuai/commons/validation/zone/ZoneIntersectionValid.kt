package com.noctuai.commons.validation.zone

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@MustBeDocumented
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ZoneIntersectionValidator::class])
annotation class ZoneIntersectionValid(
    val message: String = "Zone cannot be a self-intersecting polygon",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)
