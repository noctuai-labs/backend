package com.noctuai.auth.service

import com.noctuai.auth.exceptions.UserNotAuthorizedException
import com.noctuai.auth.utils.UserDetailsImpl
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service

@Service
class CurrentUserService {

    fun getCurrentUser(): UserDetailsImpl {
        return SecurityContextHolder.getContext().authentication?.let { it.principal as UserDetailsImpl }
            ?: throw UserNotAuthorizedException()
    }
}
