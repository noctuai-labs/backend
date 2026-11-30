package com.noctuai.auth.provider

import com.noctuai.auth.config.ApiSecurityProperties
import com.noctuai.auth.utils.asGrantedAuthority
import com.noctuai.commons.enums.user.UserRole
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetails
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class ApiKeyFilter(
    apiSecurityProperties: ApiSecurityProperties
) : OncePerRequestFilter() {
    private val klogger = KotlinLogging.logger { }
    private val apiKeys = apiSecurityProperties.apiKeys.associateBy { it.key }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val apiKey = request.getHeader(API_KEY_HEADER)?.let { apiKeys[it] }
        if (apiKey != null) {
            val authentication = ApiKeyAuthentication(apiKey.key).apply { details = WebAuthenticationDetails(request) }
            SecurityContextHolder.getContext().authentication = authentication
            klogger.debug { "Authorized request for API key consumer ${apiKey.consumer}" }
        }
        filterChain.doFilter(request, response)
    }

    companion object {
        const val API_KEY_HEADER = "x-api-key"
    }
}

class ApiKeyAuthentication(private val apiKey: String) : AbstractAuthenticationToken(
    listOf(UserRole.ADMINISTRATOR.asGrantedAuthority())
) {
    init {
        isAuthenticated = true
    }

    override fun getCredentials() = null
    override fun getPrincipal() = apiKey
}
