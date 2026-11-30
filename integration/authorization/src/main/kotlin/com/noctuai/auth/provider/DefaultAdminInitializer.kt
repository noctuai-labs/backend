package com.noctuai.auth.provider

import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.commons.enums.user.UserRole
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty("application.security.use-default-admin-user", havingValue = "true", matchIfMissing = true)
class DefaultAdminInitializer(
    userAuthRepository: UserAuthRepository,
    passwordEncoder: PasswordEncoder,

    @Value("\${application.security.admin.email}")
    private val adminLogin: String,

    @Value("\${application.security.admin.firstName}")
    private val adminFirstName: String,

    @Value("\${application.security.admin.lastName}")
    private val adminLastName: String,

    @Value("\${application.security.admin.password}")
    private val adminPassword: String,

    @Value("\${application.security.admin.mustChangePassword}")
    private val adminMustChangePassword: Boolean
) {
    init {
        if (!userAuthRepository.existsByEmail(adminLogin)) {
            userAuthRepository.save(
                User(
                    email = adminLogin,
                    firstName = adminFirstName,
                    lastName = adminLastName,
                    role = UserRole.ADMINISTRATOR,
                    passwordHash = passwordEncoder.encode(adminPassword),
                    mustChangePassword = adminMustChangePassword
                )
            )
        }
    }
}
