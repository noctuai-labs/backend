package com.noctuai.auth.utils

import com.noctuai.commons.enums.user.UserRole
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.util.UUID

data class UserDetailsImpl(
    val id: UUID,
    val email: String,
    val firstName: String,
    val lastName: String,
    private val password: String,
    val role: UserRole,
    val mustChangePassword: Boolean
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> = buildList {
        add(role.asGrantedAuthority())
        addAll(role.privileges.map { it.asGrantedAuthority() })
    }

    override fun getPassword(): String = password

    override fun getUsername(): String = email

    override fun isAccountNonExpired(): Boolean = true

    override fun isAccountNonLocked(): Boolean = true

    override fun isCredentialsNonExpired(): Boolean = true

    override fun isEnabled(): Boolean = true
}
