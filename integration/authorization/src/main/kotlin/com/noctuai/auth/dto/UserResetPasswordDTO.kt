package com.noctuai.auth.dto

import com.noctuai.auth.validation.PasswordRequirementsValid
import jakarta.validation.constraints.NotBlank

data class UserResetPasswordDTO(
    val email: String,

    @field:NotBlank
    @field:PasswordRequirementsValid
    val newPassword: String,

    val mustChangePassword: Boolean
)
