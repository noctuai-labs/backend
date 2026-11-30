package com.noctuai.standalone.service.extensions

import com.noctuai.auth.model.User
import com.noctuai.commons.dto.user.UserDTO

fun User.toUserDTO() = UserDTO(
    firstName = firstName,
    lastName = lastName,
    email = email,
    role = role
)
