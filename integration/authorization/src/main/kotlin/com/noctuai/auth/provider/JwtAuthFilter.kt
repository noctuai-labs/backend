package com.noctuai.auth.provider

import com.noctuai.auth.service.UserDetailsServiceImpl
import com.noctuai.auth.utils.JwtTokenUtil
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthFilter(
    private val userDetailsService: UserDetailsServiceImpl,
    private val jwtTokenUtil: JwtTokenUtil
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        try {
            val jwt = request.getJwtTokenOrNull()
            if (jwt != null && jwtTokenUtil.validateJwtToken(jwt)) {
                val email = jwtTokenUtil.getSubjectFromJwtToken(jwt)
                val userDetails: UserDetails = userDetailsService.loadUserByUsername(email)
                val authentication = UsernamePasswordAuthenticationToken(userDetails, null, userDetails.authorities)
                authentication.details = WebAuthenticationDetailsSource().buildDetails(request)
                SecurityContextHolder.getContext().authentication = authentication
            }
        } catch (e: Exception) {
            logger.error("Cannot set user authentication", e)
        }
        filterChain.doFilter(request, response)
    }

    private fun HttpServletRequest.getJwtTokenOrNull() =
        getHeader(JwtTokenUtil.TOKEN_HEADER)
            ?.takeIf { it.startsWith(JwtTokenUtil.TOKEN_PREFIX) }
            ?.substringAfter(" ")
}
