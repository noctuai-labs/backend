package com.noctuai.auth.service

import com.noctuai.auth.utils.UserDetailsImpl
import com.noctuai.commons.enums.user.UserRole
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolder
import java.util.UUID

class CurrentUserServiceTest {
    private val tested = CurrentUserService()

    @Test
    fun `should return currently logged user`() {
        // Given
        val userDetails = UserDetailsImpl(
            id = UUID.randomUUID(),
            email = "test@example.com",
            firstName = "test",
            lastName = "test",
            password = "PasswordHash",
            role = UserRole.ADMINISTRATOR,
            mustChangePassword = false
        )

        mockkStatic(SecurityContextHolder::class)
        val securityContextMock: SecurityContext = mockk()
        val authenticationMock: Authentication = mockk(relaxed = true)
        every { authenticationMock.principal } returns userDetails
        every { securityContextMock.authentication } returns authenticationMock
        every { SecurityContextHolder.getContext() } returns securityContextMock

        // When
        val result = tested.getCurrentUser()

        // Then
        Assertions.assertNotNull(result)
        Assertions.assertEquals(userDetails.id, result.id)
    }
}
