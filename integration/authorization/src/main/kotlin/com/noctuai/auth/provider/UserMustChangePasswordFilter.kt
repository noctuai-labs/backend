package com.noctuai.auth.provider

import com.noctuai.auth.exceptions.UserMustChangePasswordException
import com.noctuai.auth.utils.UserDetailsImpl
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.util.matcher.AntPathRequestMatcher
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class UserMustChangePasswordFilter : OncePerRequestFilter() {
    private val ignoredPaths = AntPathRequestMatcher("/user/auth/changePassword")

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        return ignoredPaths.matches(request)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val principal = SecurityContextHolder.getContext().authentication?.principal
        if (principal is UserDetailsImpl && principal.mustChangePassword) {
            throw UserMustChangePasswordException()
        }
        filterChain.doFilter(request, response)
    }
}
