package com.noctuai.auth.service

import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.auth.utils.UserDetailsImpl
import com.noctuai.commons.enums.user.UserRole
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.core.userdetails.UsernameNotFoundException

class UserDetailsServiceImplTest {
    private val userAuthRepository: UserAuthRepository = mockk()

    private val tested = UserDetailsServiceImpl(userAuthRepository)

    @Test
    fun `should load users by email`() {
        // Given
        val email = "test@example.com"
        val entity = User(
            email = email,
            firstName = "Imie",
            lastName = "Nazwisko",
            role = UserRole.GUEST,
            passwordHash = "PasswordHash",
            mustChangePassword = true
        )
        every { userAuthRepository.findByEmail(email) } returns entity

        // When
        val result = tested.loadUserByUsername(email)

        // Then
        Assertions.assertInstanceOf(UserDetailsImpl::class.java, result)
        val typedResult = result as UserDetailsImpl

        assertEquals(entity.email, typedResult.email)
        assertEquals(entity.firstName, typedResult.firstName)
        assertEquals(entity.lastName, typedResult.lastName)
        assertEquals(entity.role, typedResult.role)
        assertEquals(entity.mustChangePassword, typedResult.mustChangePassword)
    }

    @Test
    fun `should throw UsernameNotFoundException exception if user with email does not exist`() {
        // Given
        val email = "test@example.com"
        every { userAuthRepository.findByEmail(email) } returns null

        // When Then
        assertThrows<UsernameNotFoundException> {
            tested.loadUserByUsername(email)
        }
    }
}
