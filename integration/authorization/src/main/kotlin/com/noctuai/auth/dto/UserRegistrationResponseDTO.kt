package com.noctuai.auth.dto

data class UserRegistrationResponseDTO(
    val message: String,
    val email: String,
    val mustChangePassword: Boolean
)
