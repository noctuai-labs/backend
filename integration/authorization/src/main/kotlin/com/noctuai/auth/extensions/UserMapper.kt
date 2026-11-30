package com.noctuai.auth.extensions

import com.noctuai.auth.dto.UserAuthDTO
import com.noctuai.auth.model.User

fun User.toUserAuthDTO() = UserAuthDTO(
    email = email,
    mustChangePassword = mustChangePassword
)
