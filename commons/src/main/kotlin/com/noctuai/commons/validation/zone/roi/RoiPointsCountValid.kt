package com.noctuai.commons.validation.zone.roi

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@MustBeDocumented
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [RoiPointsCountValidator::class])
annotation class RoiPointsCountValid(
    val message: String = "Zone points are not defining diagonal",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
    val pointsCount: Int = 2
)
