package com.noctuai.auth.controller

import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.dto.UserLoginResponseDTO
import com.noctuai.auth.dto.UserLoginResult
import com.noctuai.auth.service.UserAuthService
import com.noctuai.auth.utils.JwtTokenUtil
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

internal class UserAuthControllerTest {
    private val userAuthService: UserAuthService = mockk()

    private val tested = UserAuthController(userAuthService)

    @Test
    fun `should return jwt token when service returns positive login result`() {
        // Given
        val userLoginDTO = UserLoginDTO("test@example.com", "password")
        val jwt = "jwtTokenString"
        val mustChangePassword = false
        every {
            userAuthService.loginUser(userLoginDTO)
        } returns UserLoginResult(
            jwtToken = jwt,
            mustChangePassword = false
        )
        val expectedResponse = UserLoginResponseDTO(mustChangePassword = mustChangePassword)

        // When
        val result = tested.loginUser(userLoginDTO)

        // Then
        assertThat(result.headers[JwtTokenUtil.TOKEN_HEADER]!!.single()).isEqualTo("${JwtTokenUtil.TOKEN_PREFIX}$jwt")
        assertThat(result.body).isEqualTo(expectedResponse)
    }
}
