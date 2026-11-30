package com.noctuai.standalone.service.client.filter

import com.noctuai.commons.dto.license.response.error.OutputErrorCode.INSTANCE_ID_ALREADY_INITIALIZED
import com.noctuai.commons.dto.license.response.error.OutputErrorCode.LICENSE_EXPIRED
import com.noctuai.commons.dto.license.response.error.OutputErrorCode.REFRESH_TOKEN_EXPIRED
import com.noctuai.commons.dto.license.response.error.OutputErrorCode.REFRESH_TOKEN_NOT_FOUND
import com.noctuai.commons.dto.license.response.error.OutputErrorCode.REFRESH_TOKEN_OUTDATED
import com.noctuai.commons.dto.license.response.error.OutputErrorCode.REFRESH_TOKEN_REQUEST_TOO_EARLY
import com.noctuai.commons.dto.license.response.error.RequestProcessingFailureResponseDTO
import com.noctuai.standalone.service.exception.licensing.online.LicenseAlreadyInitializedException
import com.noctuai.standalone.service.exception.licensing.online.LicenseExpiredException
import com.noctuai.standalone.service.exception.licensing.online.LicenseNotFoundException
import com.noctuai.standalone.service.exception.licensing.online.LicensingGenericServerException
import com.noctuai.standalone.service.exception.licensing.online.LicensingRequestValidationException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenExpiredException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenInvalidException
import com.noctuai.standalone.service.exception.licensing.online.RefreshTokenRequestedTooEarlyException
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.web.reactive.function.client.ExchangeFilterFunction
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono
import reactor.kotlin.core.publisher.toMono

object LicensingApiFilter {

    fun licensingErrorFilter(): ExchangeFilterFunction {
        return ExchangeFilterFunction.ofResponseProcessor { clientResponse ->
            if (clientResponse.statusCode().is2xxSuccessful) {
                Mono.just(clientResponse)
            } else {
                clientResponse
                    .bodyToMono<RequestProcessingFailureResponseDTO>()
                    .flatMap { errorBody ->
                        errorBody.mapToException(clientResponse.statusCode()).toMono()
                    }
            }
        }
    }

    private fun RequestProcessingFailureResponseDTO.mapToException(
        responseStatusCode: HttpStatusCode
    ) = when (outputErrorCode) {
        LICENSE_EXPIRED -> LicenseExpiredException("This license is expired - ${toExceptionMessage()}")
        REFRESH_TOKEN_EXPIRED -> RefreshTokenExpiredException("Refresh token expired - ${toExceptionMessage()}")
        REFRESH_TOKEN_OUTDATED, REFRESH_TOKEN_NOT_FOUND ->
            RefreshTokenInvalidException("Refresh token invalid - ${toExceptionMessage()}")

        REFRESH_TOKEN_REQUEST_TOO_EARLY -> RefreshTokenRequestedTooEarlyException(
            "Refresh token requested too early - ${toExceptionMessage()}"
        )

        INSTANCE_ID_ALREADY_INITIALIZED -> LicenseAlreadyInitializedException(
            "This application is already initialized with this license - ${toExceptionMessage()}"
        )

        else -> when (responseStatusCode) {
            HttpStatus.NOT_FOUND ->
                LicenseNotFoundException("License for given key not found - ${toExceptionMessage()}")

            HttpStatus.BAD_REQUEST ->
                LicensingRequestValidationException("Licensing request validation failed - ${toExceptionMessage()}")

            else -> LicensingGenericServerException(toExceptionMessage())
        }
    }

    private fun RequestProcessingFailureResponseDTO.toExceptionMessage() =
        "Licensing server error code: ${outputErrorCode.name}, requestId: $requestId"
}
