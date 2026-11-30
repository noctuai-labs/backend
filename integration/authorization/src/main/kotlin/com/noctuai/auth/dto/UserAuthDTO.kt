package com.noctuai.auth.dto

data class UserAuthDTO(
    val email: String,
    val mustChangePassword: Boolean
)
