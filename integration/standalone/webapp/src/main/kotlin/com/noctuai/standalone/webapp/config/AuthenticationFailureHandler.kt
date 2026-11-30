package com.noctuai.standalone.webapp.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.noctuai.commons.exception.ExceptionDTO
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AuthenticationFailureHandler(private val objectMapper: ObjectMapper) : AuthenticationEntryPoint {

    override fun commence(
        request: HttpServletRequest?,
        response: HttpServletResponse,
        authException: AuthenticationException?
    ) {
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = "application/json"
        objectMapper.writeValue(
            response.outputStream,
            ExceptionDTO(
                errorId = UUID.randomUUID(),
                description = authException?.message ?: "Details not provided."
            )
        )
    }
}
