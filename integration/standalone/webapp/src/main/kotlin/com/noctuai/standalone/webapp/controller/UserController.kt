package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.dto.PageableDTO
import com.noctuai.commons.dto.user.UserDTO
import com.noctuai.commons.dto.user.UserUpdateDTO
import com.noctuai.standalone.service.service.UserService
import com.noctuai.standalone.webapp.validation.user.NotCurrentUser
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/user")
@SecurityRequirement(name = "JWT Security")
@Validated
class UserController(
    private val userService: UserService
) {

    @Operation(
        summary = "Get paginated users list.",
        responses = [
            ApiResponse(
                description = "List of users with page information",
                responseCode = "200"
            )
        ]
    )
    @GetMapping("/list")
    fun listUsers(
        @RequestParam(required = false, defaultValue = "0") page: Int?,
        @RequestParam(required = false) size: Int?
    ): PageableDTO<UserDTO> {
        return userService.listUsers(page, size)
    }

    @Operation(
        summary = "Get user by email.",
        responses = [
            ApiResponse(
                description = "User information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "User not found",
                responseCode = "404"
            )
        ]
    )
    @GetMapping("/{email}")
    fun getUser(
        @PathVariable email: String
    ): UserDTO {
        return userService.getUser(email)
    }

    @Operation(
        summary = "Delete user by email.",
        responses = [
            ApiResponse(
                description = "User deleted",
                responseCode = "200"
            ),
            ApiResponse(
                description = "User not found",
                responseCode = "404"
            )
        ]
    )
    @DeleteMapping("/{email}")
    fun deleteUser(
        @PathVariable @NotCurrentUser
        email: String
    ) {
        return userService.deleteUser(email)
    }

    @Operation(
        summary = "Update user.",
        responses = [
            ApiResponse(
                description = "Updated user information",
                responseCode = "200"
            ),
            ApiResponse(
                description = "User not found",
                responseCode = "404"
            )
        ]
    )
    @PatchMapping("/{email}")
    fun updateUser(
        @PathVariable email: String,
        @RequestBody @Valid
        userUpdateDTO: UserUpdateDTO
    ): UserDTO {
        return userService.updateUser(email, userUpdateDTO)
    }
}
