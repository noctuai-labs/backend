package com.noctuai.standalone.webapp.validation.user

import com.noctuai.auth.exceptions.UserSelfModificationException
import com.noctuai.auth.service.CurrentUserService
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import org.springframework.beans.factory.annotation.Autowired

open class NotCurrentUserValidator : ConstraintValidator<NotCurrentUser, String> {

    @Autowired
    private lateinit var currentUserService: CurrentUserService

    override fun isValid(email: String?, context: ConstraintValidatorContext?): Boolean {
        val currentUser = currentUserService.getCurrentUser()
        if (email == currentUser.email) {
            throw UserSelfModificationException()
        }
        return true
    }
}
