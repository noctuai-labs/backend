package com.noctuai.auth.service

import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.auth.utils.UserDetailsImpl
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class UserDetailsServiceImpl(private val userAuthRepository: UserAuthRepository) : UserDetailsService {
    override fun loadUserByUsername(email: String): UserDetails {
        val user = userAuthRepository.findByEmail(email) ?: throw UsernameNotFoundException("User not found!")
        return UserDetailsImpl(
            id = user.id,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            password = user.passwordHash,
            role = user.role,
            mustChangePassword = user.mustChangePassword
        )
    }
}
