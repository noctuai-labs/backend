package com.noctuai.standalone.webapp.controller.advisor

import com.noctuai.commons.exception.AnalyticsNotFoundException
import com.noctuai.commons.exception.ExceptionDTO
import com.noctuai.commons.exception.GenericException
import com.noctuai.commons.exception.LicenseNotInitializedException
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.commons.exception.StreamAlreadyExistsException
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.commons.exception.UnsupportedAnalyticsOperationException
import com.noctuai.loadbalancer.exceptions.NoVPABoxAvailableException
import com.noctuai.standalone.service.exception.AnalyticsLicenseLimitExceeded
import com.noctuai.standalone.service.exception.AnalyticsLicenseNotFound
import com.noctuai.standalone.service.exception.InvalidRTSPStreamException
import com.noctuai.standalone.service.exception.MissingFieldException
import com.noctuai.standalone.service.exception.NonUniqueResourceException
import com.noctuai.standalone.service.exception.RtspStreamerClientException
import com.noctuai.standalone.service.exception.StreamTagNotFoundException
import com.noctuai.standalone.service.exception.licensing.LicenseValidationException
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class ApplicationControllerAdvisor {
    private val logger = KotlinLogging.logger { }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun streamNotFoundException(exception: StreamNotFoundException): ExceptionDTO {
        logger.warn { "Stream not found for id [ ${exception.streamId} ]" }
        return ExceptionDTO(
            id = exception.streamId,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun streamAlreadyExistsException(exception: StreamAlreadyExistsException): ExceptionDTO {
        logger.warn { "Stream with id [ ${exception.streamId} ] already exists!" }
        return ExceptionDTO(
            id = exception.streamId,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun metadataNotFoundException(exception: MetadataNotFoundException): ExceptionDTO {
        logger.warn(exception) { "Mapping MetadataNotFoundException: ${exception.message}" }
        return ExceptionDTO(
            id = "${exception.streamId}/${exception.analyticsType}",
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun noVPABoxAvailableException(exception: NoVPABoxAvailableException): ExceptionDTO {
        logger.warn { "No VPA Box available!" }
        return ExceptionDTO(
            id = null,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.FORBIDDEN)
    fun analyticsLicenseLimitExceededException(exception: AnalyticsLicenseLimitExceeded): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun analyticsNotFoundException(exception: AnalyticsLicenseNotFound): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun methodArgumentNotValidException(exception: MethodArgumentNotValidException): ExceptionDTO {
        logger.warn { "Validation error!" }
        return ExceptionDTO(
            id = null,
            errorId = UUID.randomUUID(),
            description = exception.bindingResult.fieldErrors.joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun methodArgumentNotValidException(exception: MissingFieldException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun invalidRTSPStreamException(exception: InvalidRTSPStreamException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun analyticsNotFoundException(exception: AnalyticsNotFoundException): ExceptionDTO {
        logger.warn { "Analytics ${exception.analyticsType} not found for stream with id [ ${exception.streamId} ]!" }
        return ExceptionDTO(
            id = exception.streamId,
            genericException = exception
        )
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun unsupportedAnalyticsOperationException(exception: UnsupportedAnalyticsOperationException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun licenseNotInitializedException(exception: LicenseNotInitializedException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun rtspStreamerClientException(exception: RtspStreamerClientException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.FORBIDDEN)
    fun licenseNotInitiatedException(exception: LicenseValidationException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun streamTagNotFoundException(exception: StreamTagNotFoundException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun nonUniqueResourceException(exception: NonUniqueResourceException): ExceptionDTO =
        exception.logMessageAndReturnExceptionDTO()

    private inline fun <reified T : GenericException> T.logMessageAndReturnExceptionDTO(): ExceptionDTO {
        val errorId = UUID.randomUUID().toString()
        logger.warn { "Handling ${T::class.simpleName} with given ID: $errorId, exception message: $message" }
        return ExceptionDTO(id = errorId, genericException = this)
    }
}
