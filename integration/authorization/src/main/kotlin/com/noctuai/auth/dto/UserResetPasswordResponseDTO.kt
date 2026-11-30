package com.noctuai.auth.dto

data class UserResetPasswordResponseDTO(
    val email: String,
    val mustChangePassword: Boolean
)
