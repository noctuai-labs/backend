package com.noctuai.standalone.webapp.controller.advisor

import com.noctuai.commons.exception.ExceptionDTO
import com.noctuai.commons.exception.GenericException
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
class GenericControllerAdvisor {
    private val logger = KotlinLogging.logger { }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    fun genericException(exception: GenericException): ExceptionDTO {
        val errorId = UUID.randomUUID().toString()
        logger.warn { "Using generic exception mapping for error with given ID: $errorId, exception message: ${exception.message}" }
        return ExceptionDTO(id = errorId, genericException = exception)
    }
}
