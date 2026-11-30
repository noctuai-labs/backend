package com.noctuai.auth.provider

import com.noctuai.auth.utils.JwtTokenUtil
import com.noctuai.auth.utils.UserDetailsImpl
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.util.matcher.AntPathRequestMatcher
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtRefreshTokenFilter(
    private val jwtTokenUtil: JwtTokenUtil
) : OncePerRequestFilter() {
    private val ignoredPaths = AntPathRequestMatcher("/user/auth/changePassword")

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        return ignoredPaths.matches(request)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        try {
            val principal = SecurityContextHolder.getContext().authentication?.principal
            if (principal is UserDetailsImpl) {
                val freshJwt = jwtTokenUtil.generateJwtToken(principal)
                response.setHeader(JwtTokenUtil.TOKEN_HEADER, "${JwtTokenUtil.TOKEN_PREFIX}$freshJwt")
            }
        } catch (e: Exception) {
            logger.error("Cannot set jwt response", e)
        }
        filterChain.doFilter(request, response)
    }
}
