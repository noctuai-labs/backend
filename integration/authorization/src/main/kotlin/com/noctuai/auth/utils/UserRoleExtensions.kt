package com.noctuai.auth.utils

import com.noctuai.commons.enums.user.UserRole
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority

fun UserRole.asGrantedAuthority(): GrantedAuthority = SimpleGrantedAuthority(this.prefixed())

fun UserRole.prefixed(): String = "ROLE_$name"
