package com.noctuai.auth.utils

import com.noctuai.commons.enums.user.UserPrivilege
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority

fun UserPrivilege.asGrantedAuthority(): GrantedAuthority = SimpleGrantedAuthority(this.name)
