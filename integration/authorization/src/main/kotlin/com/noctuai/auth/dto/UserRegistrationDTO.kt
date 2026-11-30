package com.noctuai.auth.dto

import com.noctuai.auth.validation.EmailValid
import com.noctuai.auth.validation.PasswordRequirementsValid
import com.noctuai.commons.enums.user.UserRole
import jakarta.validation.constraints.NotBlank

data class UserRegistrationDTO(
    @field:NotBlank
    @field:EmailValid
    val email: String,

    @field:NotBlank
    val firstName: String,

    @field:NotBlank
    val lastName: String,

    @field:NotBlank
    @field:PasswordRequirementsValid
    val password: String,

    val role: UserRole,
    val mustChangePassword: Boolean
)
