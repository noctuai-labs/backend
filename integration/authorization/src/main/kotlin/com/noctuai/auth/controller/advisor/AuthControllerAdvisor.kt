package com.noctuai.auth.controller.advisor

import com.noctuai.auth.exceptions.UserLoginNotExistsException
import com.noctuai.auth.exceptions.UserMustChangePasswordException
import com.noctuai.auth.exceptions.UserNotAuthorizedException
import com.noctuai.auth.exceptions.UserRegistrationEmailAlreadyExistsException
import com.noctuai.auth.exceptions.UserSelfModificationException
import com.noctuai.commons.exception.ExceptionDTO
import com.noctuai.commons.exception.ValidationException
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AuthControllerAdvisor {

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun validationException(exception: ValidationException): ExceptionDTO {
        return ExceptionDTO(
            id = null,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun userLoginNotExistsException(exception: UserLoginNotExistsException): ExceptionDTO {
        return ExceptionDTO(
            id = null,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun userNotAuthorizedException(exception: UserNotAuthorizedException): ExceptionDTO {
        return ExceptionDTO(
            id = null,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun userRegistrationEmailAlreadyExistsException(exception: UserRegistrationEmailAlreadyExistsException): ExceptionDTO {
        return ExceptionDTO(
            id = null,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun userMustChangePasswordException(exception: UserMustChangePasswordException): ExceptionDTO {
        return ExceptionDTO(
            errorId = UUID.randomUUID(),
            description = "User must change password"
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun userSelfModificationException(exception: UserSelfModificationException): ExceptionDTO {
        return ExceptionDTO(
            errorId = UUID.randomUUID(),
            description = "User cannot operate on own account"
        )
    }
}
