package com.noctuai.auth.provider

import com.noctuai.auth.repository.UserAuthRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.password.PasswordEncoder

internal class DefaultAdminInitializerTest {
    private val userAuthRepository: UserAuthRepository = mockk()
    private val passwordEncoder: PasswordEncoder = mockk()

    @BeforeEach
    fun setUp() {
        every { userAuthRepository.save(any()) } answers { firstArg() }
        every { passwordEncoder.encode(any()) } returns "PASSWORDHASH"
    }

    @Test
    fun `should add default admin if not exists`() {
        // Given
        val adminLogin = "login"
        val adminFirstName = "admin"
        val adminLastName = "admin"
        val adminPassword = "admin"
        val adminMustChangePassword = false

        every { userAuthRepository.existsByEmail(adminLogin) } returns false

        // When
        DefaultAdminInitializer(
            userAuthRepository = userAuthRepository,
            passwordEncoder = passwordEncoder,
            adminLogin = adminLogin,
            adminFirstName = adminFirstName,
            adminLastName = adminLastName,
            adminPassword = adminPassword,
            adminMustChangePassword = adminMustChangePassword
        )

        // Then
        verify(exactly = 1) { userAuthRepository.save(any()) }
    }

    @Test
    fun `should not add default admin if already exists`() {
        // Given
        val adminLogin = "login"
        val adminFirstName = "admin"
        val adminLastName = "admin"
        val adminPassword = "admin"
        val adminMustChangePassword = false

        every { userAuthRepository.existsByEmail(adminLogin) } returns true

        // When
        DefaultAdminInitializer(
            userAuthRepository = userAuthRepository,
            passwordEncoder = passwordEncoder,
            adminLogin = adminLogin,
            adminFirstName = adminFirstName,
            adminLastName = adminLastName,
            adminPassword = adminPassword,
            adminMustChangePassword = adminMustChangePassword
        )

        // Then
        verify(exactly = 0) { userAuthRepository.save(any()) }
    }
}
