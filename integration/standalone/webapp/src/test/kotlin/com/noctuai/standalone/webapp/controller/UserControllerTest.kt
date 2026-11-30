package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.dto.user.UserUpdateDTO
import com.noctuai.commons.enums.user.UserRole
import com.noctuai.standalone.service.service.UserService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

internal class UserControllerTest {
    private val userService: UserService = mockk()

    private val tested = UserController(userService)

    @Test
    fun `should delegate getUser to service`() {
        // Given
        val email = "test@example.com"
        every { userService.getUser(any()) } returns mockk(relaxed = true)

        // When
        tested.getUser(email)

        // Then
        verify(exactly = 1) { userService.getUser(email) }
    }

    @Test
    fun `should delegate deleteUser to service`() {
        // Given
        val email = "test@example.com"
        every { userService.deleteUser(any()) } returns mockk(relaxed = true)

        // When
        tested.deleteUser(email)

        // Then
        verify(exactly = 1) {
            userService.deleteUser(email)
        }
    }

    @Test
    fun `should delegate updateStream to service`() {
        // Given
        val email = "test@example.com"
        val request = UserUpdateDTO("newName", "newLastName", UserRole.ADMINISTRATOR)

        every { userService.updateUser(any(), any()) } returns mockk(relaxed = true)

        // When
        tested.updateUser(email, request)

        // Then
        verify(exactly = 1) { userService.updateUser(email, request) }
    }
}
