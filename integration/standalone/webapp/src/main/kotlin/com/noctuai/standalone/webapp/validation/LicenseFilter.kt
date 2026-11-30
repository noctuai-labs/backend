package com.noctuai.standalone.webapp.validation

import com.noctuai.standalone.service.service.license.LicenseService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.util.AntPathMatcher
import org.springframework.web.filter.OncePerRequestFilter

private val EXCLUDED_PATTERNS = listOf("/license/**", "/actuator/health")

@Component
class LicenseFilter(private val licenseService: LicenseService) : OncePerRequestFilter() {
    private val pathMatcher = AntPathMatcher()

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        licenseService.ensureLicenseStillValid()
        filterChain.doFilter(request, response)
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        EXCLUDED_PATTERNS.any { pattern -> pathMatcher.match(pattern, request.servletPath) }
}
