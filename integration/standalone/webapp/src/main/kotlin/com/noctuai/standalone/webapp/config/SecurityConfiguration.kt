package com.noctuai.standalone.webapp.config

import com.noctuai.auth.provider.ApiKeyFilter
import com.noctuai.auth.provider.JwtAuthFilter
import com.noctuai.auth.provider.JwtRefreshTokenFilter
import com.noctuai.auth.provider.UserMustChangePasswordExceptionHandlerFilter
import com.noctuai.auth.provider.UserMustChangePasswordFilter
import com.noctuai.auth.utils.prefixed
import com.noctuai.commons.enums.user.UserRole
import com.noctuai.standalone.webapp.validation.LicenseFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.authentication.logout.LogoutFilter

@Configuration
@Order(1)
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
class SecurityConfiguration(
    private val jwtAuthFilter: JwtAuthFilter,
    private val jwtRefreshTokenFilter: JwtRefreshTokenFilter,
    private val userMustChangePasswordFilter: UserMustChangePasswordFilter,
    private val licenseFilter: LicenseFilter,
    private val apiKeyFilter: ApiKeyFilter,
    private val licenseValidationExceptionHandlerFilter: LicenseValidationExceptionHandlerFilter,
    private val userMustChangePasswordExceptionHandlerFilter: UserMustChangePasswordExceptionHandlerFilter,
    private val authenticationFailureHandler: AuthenticationFailureHandler
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http {
            cors {}
            csrf { disable() }
            exceptionHandling { authenticationEntryPoint = authenticationFailureHandler }
            authorizeRequests {
                authorize("/user/auth/changePassword", authenticated)
                authorize("/swagger-ui/**", permitAll)
                authorize("/user/auth/login", permitAll)
                authorize("/user/**", hasAuthority(UserRole.ADMINISTRATOR.prefixed()))
                authorize(
                    method = HttpMethod.GET,
                    pattern = "/license",
                    access = hasAuthority(UserRole.GUEST.prefixed())
                )
                authorize("/v3/**", permitAll)
                authorize("/actuator/health", permitAll)
                authorize("/actuator/prometheus", permitAll)
                authorize("/error", permitAll)
                authorize(method = HttpMethod.GET, pattern = "/**", authenticated)
                authorize(anyRequest, hasAuthority(UserRole.ADMINISTRATOR.prefixed()))
            }
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
            addFilterAfter<LogoutFilter>(userMustChangePasswordExceptionHandlerFilter)
            addFilterAfter<LogoutFilter>(licenseValidationExceptionHandlerFilter)
            addFilterBefore<UsernamePasswordAuthenticationFilter>(apiKeyFilter)
            addFilterAfter<UsernamePasswordAuthenticationFilter>(jwtAuthFilter)
            addFilterAfter<JwtAuthFilter>(jwtRefreshTokenFilter)
            addFilterAfter<JwtRefreshTokenFilter>(userMustChangePasswordFilter)
            addFilterAfter<LogoutFilter>(licenseFilter)
        }
        return http.build()
    }
}
