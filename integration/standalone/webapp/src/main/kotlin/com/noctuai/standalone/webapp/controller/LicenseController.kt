package com.noctuai.standalone.webapp.controller

import com.noctuai.standalone.service.service.license.LicenseService
import com.noctuai.standalone.webapp.model.LicenseResponseDTO
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/license")
class LicenseController(private val licenseService: LicenseService) {

    @Operation(
        summary = "Get information about license.",
        responses = [
            ApiResponse(
                description = "License information",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = LicenseResponseDTO::class))]
            )
        ]
    )
    @GetMapping
    fun getLicense(): LicenseResponseDTO {
        val expirationDate = licenseService.getLicenseExpireDateOrThrow()
        return LicenseResponseDTO(
            expirationDate = expirationDate,
            lifetime = expirationDate == null
        )
    }
}
