package com.noctuai.standalone.webapp.controller

import com.noctuai.api.service.AvailableAnalyticsService
import com.noctuai.commons.dto.AvailableAnalyticsDTO
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/available-analytics")
@SecurityRequirement(name = "JWT Security")
class AvailableAnalyticsController(
    private val availableAnalyticsService: AvailableAnalyticsService
) {
    @Operation(
        summary = "Get available analytics.",
        responses = [
            ApiResponse(
                description = "Information about available analytics",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AvailableAnalyticsDTO::class))]
            )
        ]
    )
    @GetMapping
    fun getAvailableAnalytics(): AvailableAnalyticsDTO =
        AvailableAnalyticsDTO(availableAnalyticsService.getRemainingAvailableAnalytics())
}
