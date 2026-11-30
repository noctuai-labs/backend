package com.noctuai.auth.exceptions

import com.noctuai.commons.exception.GenericException
import com.noctuai.commons.exception.ValidationException

class PasswordChangeTheSameException(
    message: String = "Password could not be same!"
) : ValidationException(message)

class EmailValidationException(
    message: String = "Email is not valid!"
) : ValidationException(message)

class UserLoginNotExistsException(
    message: String = "User not exists!"
) : GenericException(message)

class UserNotAuthorizedException(
    message: String = "User not authorized!"
) : GenericException(message)

class UserRegistrationEmailAlreadyExistsException(
    message: String = "Email already exists!"
) : GenericException(message)

class UserSelfModificationException(
    message: String = "User cannot operate on own account!"
) : GenericException(message)

class UserMustChangePasswordException(
    message: String = "User must change password"
) : GenericException(message)
