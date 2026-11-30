package com.noctuai.auth.controller

import com.noctuai.auth.dto.UserChangePasswordDTO
import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.dto.UserLoginResponseDTO
import com.noctuai.auth.service.UserAuthService
import com.noctuai.auth.utils.JwtTokenUtil
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/user/auth")
class UserAuthController(
    private val userAuthService: UserAuthService
) {

    @Operation(
        summary = "Login user with login and password. Returns JWT token in response header.",
        responses = [
            ApiResponse(
                description = "User login additional information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "Unauthorized",
                responseCode = "401"
            )
        ]
    )
    @PostMapping("/login")
    fun loginUser(
        @RequestBody @Valid
        userLoginDTO: UserLoginDTO
    ): ResponseEntity<UserLoginResponseDTO> {
        val loginResult = userAuthService.loginUser(userLoginDTO)
        return ResponseEntity.ok()
            .header(JwtTokenUtil.TOKEN_HEADER, JwtTokenUtil.TOKEN_PREFIX + loginResult.jwtToken)
            .body(UserLoginResponseDTO(loginResult.mustChangePassword))
    }

    @Operation(
        summary = "Change user password.",
        responses = [
            ApiResponse(
                description = "User change password additional information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "Unauthorized",
                responseCode = "401"
            )
        ]
    )
    @PostMapping("/changePassword")
    @SecurityRequirement(name = "JWT Security")
    fun changePassword(
        @RequestBody @Valid
        userChangePasswordDTO: UserChangePasswordDTO
    ): ResponseEntity<UserLoginResponseDTO> {
        val result = userAuthService.changeCurrentUserPassword(userChangePasswordDTO.newPassword)
        return loginUser(UserLoginDTO(result.email, userChangePasswordDTO.newPassword))
    }
}
