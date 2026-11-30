package com.noctuai.auth.dto

data class UserLoginResponseDTO(
    val mustChangePassword: Boolean,
    val message: String? = null
)

data class UserLoginResult(
    val jwtToken: String,
    val mustChangePassword: Boolean
)
