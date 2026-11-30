package com.noctuai.integrationtest.util

import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.commons.enums.user.UserRole
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils
import java.util.UUID

typealias JwtString = String

@Component
class ExistingUsersFactory(
    private val userAuthRepository: UserAuthRepository,
    private val passwordEncoder: PasswordEncoder
) {
    fun createAndLoginUser(role: UserRole): JwtString {
        val password = UUID.randomUUID().toString()
        val user = User(
            email = "${RandomStringUtils.randomAlphabetic(10)}@testEmail.com",
            firstName = RandomStringUtils.randomAlphabetic(15),
            lastName = RandomStringUtils.randomAlphabetic(15),
            role = role,
            passwordHash = passwordEncoder.encode(password),
            mustChangePassword = false
        )
        userAuthRepository.save(user)
        val loginDTO = UserLoginDTO(user.email, password)
        return RestCalls.loginAndRetrieveJwtToken(loginDTO)
    }
}
