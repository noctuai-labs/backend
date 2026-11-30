package com.noctuai.auth.validation

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [PasswordRequirementsValidator::class])
annotation class PasswordRequirementsValid(
    val message: String = "Password requirements not met",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)
