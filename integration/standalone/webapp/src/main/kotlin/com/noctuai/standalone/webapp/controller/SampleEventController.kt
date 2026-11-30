package com.noctuai.standalone.webapp.controller

import com.noctuai.eventprocessor.service.SampleEventService
import com.noctuai.standalone.webapp.model.SampleAnalyticsTypeDTO
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@SecurityRequirement(name = "JWT Security")
class SampleEventController(
    private val sampleEventService: SampleEventService
) {

    @Operation(
        summary = "Send test events for analyticsType",
        responses = [
            ApiResponse(
                description = "Sent test events successfully",
                responseCode = "200"
            ),
            ApiResponse(
                description = "Bad request",
                responseCode = "400"
            )
        ]
    )
    @PostMapping("/camera/{streamId}/test-event/{analyticsType}")
    fun sendTestEvents(
        @PathVariable streamId: UUID,
        @PathVariable analyticsType: SampleAnalyticsTypeDTO
    ) {
        sampleEventService.sendSampleEvents(streamId.toString(), analyticsType.sampleAnalyticsType)
    }
}
