package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.standalone.service.service.analytics.AnalyticsEventingSettingsService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/stream/{streamId}/analytics/{analyticsType}/settings")
@SecurityRequirement(name = "JWT Security")
class AnalyticsEventingSettingsController(
    private val analyticsEventingSettingsService: AnalyticsEventingSettingsService
) {

    @Operation(
        summary = "Update event generation settings for analytics and stream.",
        responses = [
            ApiResponse(
                description = "Analytics event generation settings",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AnalyticsEventingSettingsDTO::class))]
            ),
            ApiResponse(
                description = "Validation exception",
                responseCode = "400"
            ),
            ApiResponse(
                description = "Stream/Analytics/`Analytics event settings` not found",
                responseCode = "404"
            )
        ]
    )
    @PutMapping
    fun updateAnalyticsSettings(
        @PathVariable streamId: String,
        @PathVariable analyticsType: AnalyticsType,
        @RequestBody @Valid
        analyticsEventingSettingsDTO: AnalyticsEventingSettingsDTO
    ): AnalyticsEventingSettingsDTO = analyticsEventingSettingsService.updateEventingSettings(
        streamId,
        analyticsType,
        analyticsEventingSettingsDTO
    )

    @Operation(
        summary = "Get event generation settings for analytics and stream.",
        responses = [
            ApiResponse(
                description = "Analytics event generation settings",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AnalyticsEventingSettingsDTO::class))]
            ),
            ApiResponse(
                description = "Stream/Analytics/`Analytics event settings` not found",
                responseCode = "404"
            )
        ]
    )
    @GetMapping
    fun getAnalyticsSettings(
        @PathVariable streamId: String,
        @PathVariable analyticsType: AnalyticsType
    ) = analyticsEventingSettingsService.getEventingSettings(
        streamId,
        analyticsType
    )
}
