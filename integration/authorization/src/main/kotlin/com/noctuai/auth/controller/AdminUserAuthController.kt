package com.noctuai.auth.controller

import com.noctuai.auth.dto.UserRegistrationDTO
import com.noctuai.auth.dto.UserRegistrationResponseDTO
import com.noctuai.auth.dto.UserResetPasswordDTO
import com.noctuai.auth.dto.UserResetPasswordResponseDTO
import com.noctuai.auth.service.UserAuthService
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
class AdminUserAuthController(
    private val userAuthService: UserAuthService
) {

    @Operation(
        summary = "Register user for login and password authentication.",
        responses = [
            ApiResponse(
                description = "User reset password additional information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "Validation exception/User already exists",
                responseCode = "400"
            )
        ]
    )
    @PostMapping("/register")
    @SecurityRequirement(name = "JWT Security")
    fun registerUser(
        @RequestBody @Valid
        userRegistrationDTO: UserRegistrationDTO
    ): ResponseEntity<UserRegistrationResponseDTO> {
        val userAuthDTO = userAuthService.registerUser(userRegistrationDTO)
        return ResponseEntity.ok(
            UserRegistrationResponseDTO(
                "User created",
                userAuthDTO.email,
                userAuthDTO.mustChangePassword
            )
        )
    }

    @Operation(
        summary = "Reset specific user password.",
        responses = [
            ApiResponse(
                description = "User registration information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "Validation exception/User already exists",
                responseCode = "400"
            )
        ]
    )
    @PostMapping("/resetPassword")
    @SecurityRequirement(name = "JWT Security")
    fun resetPassword(
        @RequestBody @Valid
        userResetPasswordDTO: UserResetPasswordDTO
    ): ResponseEntity<UserResetPasswordResponseDTO> {
        val userAuthDTO = userAuthService.changePassword(
            userResetPasswordDTO.email,
            userResetPasswordDTO.newPassword,
            userResetPasswordDTO.mustChangePassword
        )
        return ResponseEntity.ok(
            UserResetPasswordResponseDTO(
                userAuthDTO.email,
                userAuthDTO.mustChangePassword
            )
        )
    }
}
