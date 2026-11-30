package com.noctuai.commons.dto.user

import com.noctuai.commons.enums.user.UserRole

data class UserUpdateDTO(
    val firstName: String? = null,
    val lastName: String? = null,
    val role: UserRole? = null
)
