package com.noctuai.standalone.webapp.config

import com.noctuai.standalone.service.exception.licensing.LicenseValidationException
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.servlet.DispatcherServlet.HANDLER_EXCEPTION_RESOLVER_BEAN_NAME
import org.springframework.web.servlet.HandlerExceptionResolver

@Component
class LicenseValidationExceptionHandlerFilter(
    @Qualifier(HANDLER_EXCEPTION_RESOLVER_BEAN_NAME) private val exceptionResolver: HandlerExceptionResolver
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        try {
            filterChain.doFilter(request, response)
        } catch (e: LicenseValidationException) {
            exceptionResolver.resolveException(request, response, null, e)
        }
    }
}
