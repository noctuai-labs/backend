package com.noctuai.commons.enums.user

enum class UserRole(val privileges: Set<UserPrivilege> = emptySet()) {
    ADMINISTRATOR(
        setOf(
            UserPrivilege.READ_SYSTEM,
            UserPrivilege.READ_SYSTEM_SENSITIVE,
            UserPrivilege.READ_SYSTEM_SECRET,
            UserPrivilege.WRITE_SYSTEM,
            UserPrivilege.UNRECOVERABLE,
            UserPrivilege.READ_MEDIA,
            UserPrivilege.ACTUATE
        )
    ),
    GUEST(
        setOf(
            UserPrivilege.READ_SYSTEM,
            UserPrivilege.READ_MEDIA
        )
    )
}
