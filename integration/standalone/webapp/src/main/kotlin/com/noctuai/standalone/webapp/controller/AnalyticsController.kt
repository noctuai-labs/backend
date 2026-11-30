package com.noctuai.standalone.webapp.controller

import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.eventprocessor.service.AnalyticsMetadataStrategyHandler
import com.noctuai.standalone.service.service.analytics.AnalyticsService
import com.noctuai.standalone.webapp.extensions.toResponseDTO
import com.noctuai.standalone.webapp.model.AnalyticsMetadataDTO
import com.noctuai.standalone.webapp.model.SwitchAnalyticsDTO
import com.noctuai.standalone.webapp.model.SwitchAnalyticsResponseDTO
import io.github.oshai.kotlinlogging.KotlinLogging
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID
import io.swagger.v3.oas.annotations.parameters.RequestBody as RequestBodyDefinition

@RestController
@RequestMapping("/stream/{streamId}/analytics")
@SecurityRequirement(name = "JWT Security")
class AnalyticsController(
    private val analyticsService: AnalyticsService,
    private val analyticsMetadataStrategyHandler: AnalyticsMetadataStrategyHandler
) {
    private val logger = KotlinLogging.logger { }

    @Operation(
        summary = "Update analytics parameters.",
        responses = [
            ApiResponse(
                description = "Typed analytics info",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AnalyticsDTO::class))]
            ),
            ApiResponse(
                description = "Validation exception",
                responseCode = "400"
            ),
            ApiResponse(
                description = "Stream/Analytics not found",
                responseCode = "404"
            )
        ]
    )
    @PutMapping
    fun updateAnalytics(
        @PathVariable streamId: String,
        @RequestBody @Valid
        analyticsUpdateDTO: AnalyticsUpdateDTO
    ): AnalyticsDTO {
        logger.info { "Received request to update analytics ${analyticsUpdateDTO.type} for stream $streamId" }
        return analyticsService.updateAnalytics(streamId, analyticsUpdateDTO)
    }

    @Operation(
        summary = "Get analytics with given type for stream.",
        responses = [
            ApiResponse(
                description = "Typed analytics info",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AnalyticsDTO::class))]
            ),
            ApiResponse(
                description = "Stream/Analytics not found",
                responseCode = "404"
            )
        ]
    )
    @GetMapping("/{analyticsType}")
    fun getAnalytics(
        @PathVariable streamId: UUID,
        @PathVariable analyticsType: AnalyticsType
    ): AnalyticsDTO {
        logger.info { "Received request to get analytics $analyticsType for streamId: $streamId" }
        return analyticsService.getAnalytics(streamId.toString(), analyticsType)
    }

    @Operation(
        summary = "Get metadata for given type for stream.",
        responses = [
            ApiResponse(
                description = "Typed analytics metadata",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = AnalyticsMetadataDTO::class))]
            ),
            ApiResponse(
                description = "Stream/Analytics not found",
                responseCode = "404"
            )
        ]
    )
    @GetMapping("/{analyticsType}/metadata")
    fun getAnalyticsMetadata(
        @PathVariable streamId: String,
        @PathVariable analyticsType: AnalyticsType
    ): AnalyticsMetadataDTO {
        logger.info { "Received request to get analytics $analyticsType metadata for streamId: $streamId" }
        return analyticsMetadataStrategyHandler
            .strategyFor(analyticsType)
            .getAnalyticsMetadata(streamId, analyticsType)
            .toResponseDTO()
    }

    @Operation(
        summary = "Enable/disable analytics for stream.",
        requestBody = RequestBodyDefinition(
            content = [Content(schema = Schema(implementation = SwitchAnalyticsDTO::class))]
        ),
        responses = [
            ApiResponse(
                description = "Information about enabled analytics types for stream",
                responseCode = "200",
                content = [Content(schema = Schema(implementation = SwitchAnalyticsResponseDTO::class))]
            ),
            ApiResponse(
                description = "Stream/Analytics not found",
                responseCode = "404"
            )
        ]
    )
    @PatchMapping("/{analyticsType}")
    fun switchAnalyticsState(
        @PathVariable streamId: String,
        @PathVariable analyticsType: AnalyticsType,
        @RequestBody @Valid
        switchAnalyticsDTO: SwitchAnalyticsDTO
    ): SwitchAnalyticsResponseDTO {
        val action = if (switchAnalyticsDTO.enabled) "enable" else "disable"
        logger.info { "Received request to $action analytics $analyticsType for streamId: $streamId" }
        val enabledAnalytics = analyticsService.switchAnalyticsState(
            streamId = streamId,
            analyticsType = analyticsType,
            enabled = switchAnalyticsDTO.enabled
        )
        return SwitchAnalyticsResponseDTO(enabledAnalytics)
    }
}
