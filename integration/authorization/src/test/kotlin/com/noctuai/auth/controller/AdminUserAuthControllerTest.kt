package com.noctuai.auth.controller

import com.noctuai.auth.dto.UserAuthDTO
import com.noctuai.auth.dto.UserRegistrationDTO
import com.noctuai.auth.dto.UserResetPasswordDTO
import com.noctuai.auth.service.UserAuthService
import com.noctuai.commons.enums.user.UserRole
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

internal class AdminUserAuthControllerTest {
    private val userAuthService: UserAuthService = mockk()

    private val tested = AdminUserAuthController(userAuthService)

    @Test
    fun `should delegate registration to service and return correct response`() {
        // Given
        val request = UserRegistrationDTO(
            email = "test@example.com",
            firstName = "test",
            lastName = "test",
            password = "password",
            role = UserRole.GUEST,
            mustChangePassword = true
        )
        every { userAuthService.registerUser(request) } returns UserAuthDTO(
            email = request.email,
            mustChangePassword = request.mustChangePassword
        )

        // When
        val result = tested.registerUser(request)

        // Then
        verify(exactly = 1) { userAuthService.registerUser(request) }
        Assertions.assertEquals(request.email, result.body?.email)
        Assertions.assertEquals(request.mustChangePassword, result.body?.mustChangePassword)
    }

    @Test
    fun `should delegate user reset password to service and return correct response`() {
        // Given
        val request = UserResetPasswordDTO(
            email = "test@example.com",
            newPassword = "newPassword",
            mustChangePassword = true
        )
        every { userAuthService.changePassword(request.email, request.newPassword, request.mustChangePassword) } returns UserAuthDTO(
            email = request.email,
            mustChangePassword = request.mustChangePassword
        )

        // When
        val result = tested.resetPassword(request)

        // Then
        verify(exactly = 1) { userAuthService.changePassword(request.email, request.newPassword, request.mustChangePassword) }
        Assertions.assertEquals(request.email, result.body?.email)
        Assertions.assertEquals(request.mustChangePassword, result.body?.mustChangePassword)
    }
}
