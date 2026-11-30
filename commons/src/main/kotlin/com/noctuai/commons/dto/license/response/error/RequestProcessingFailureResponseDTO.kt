package com.noctuai.commons.dto.license.response.error

data class RequestProcessingFailureResponseDTO(
    val requestId: String,
    val outputErrorCode: OutputErrorCode
)
