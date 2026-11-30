package com.noctuai.commons.dto.user

import com.noctuai.commons.enums.user.UserRole

data class UserDTO(
    val firstName: String,
    val lastName: String,
    val email: String,
    val role: UserRole
)
