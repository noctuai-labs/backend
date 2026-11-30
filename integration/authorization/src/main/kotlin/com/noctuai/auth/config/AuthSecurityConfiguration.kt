package com.noctuai.auth.config

import com.noctuai.auth.utils.prefixed
import com.noctuai.commons.enums.user.UserRole
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.security.access.hierarchicalroles.RoleHierarchy
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
@Order(2)
class AuthSecurityConfiguration(
    private val argon2Properties: Argon2Properties
) {

    @Bean
    fun authenticationManager(authenticationConfiguration: AuthenticationConfiguration): AuthenticationManager =
        authenticationConfiguration.authenticationManager

    @Bean
    fun roleHierarchy(): RoleHierarchy {
        val rolesHierarchy = listOf(
            UserRole.ADMINISTRATOR,
            UserRole.GUEST
        )
        val hierarchy = rolesHierarchy
            .zipWithNext { firstRole, secondRole -> "${firstRole.prefixed()} > ${secondRole.prefixed()}" }
            .joinToString("\n")
        return RoleHierarchyImpl().apply { this.setHierarchy(hierarchy) }
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = Argon2PasswordEncoder(
        argon2Properties.saltLength,
        argon2Properties.hashLength,
        argon2Properties.parallelism,
        argon2Properties.memory,
        argon2Properties.iterations
    )
}
