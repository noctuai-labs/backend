package com.noctuai.standalone.webapp.validation.user

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

@MustBeDocumented
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [NotCurrentUserValidator::class])
annotation class NotCurrentUser(
    val message: String = "User cannot operate on own account",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)
