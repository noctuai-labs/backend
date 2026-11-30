package com.noctuai.auth.model

import com.noctuai.commons.enums.user.UserRole
import com.noctuai.persistence.model.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = User.TABLE_NAME)
class User(
    @Column(name = COLUMN_PREFIX + "email", nullable = false)
    val email: String,

    @Column(name = COLUMN_PREFIX + "first_name", nullable = false)
    var firstName: String,

    @Column(name = COLUMN_PREFIX + "last_name", nullable = false)
    var lastName: String,

    @Enumerated(EnumType.STRING)
    @Column(name = COLUMN_PREFIX + "role", nullable = false)
    var role: UserRole,

    @Column(name = COLUMN_PREFIX + "registration_date", nullable = false)
    val registrationDate: OffsetDateTime = OffsetDateTime.now(),

    @Column(name = COLUMN_PREFIX + "password_hash", nullable = false)
    var passwordHash: String,

    @Column(name = COLUMN_PREFIX + "must_change_password", nullable = false)
    var mustChangePassword: Boolean
) : BaseEntity<UUID>() {
    @Id
    @Column(name = COLUMN_PREFIX + "id")
    override val id: UUID = UUID.randomUUID()

    override fun toString() = "User(" +
        "id=$id, " +
        "email=$email, " +
        "firstName=$firstName, " +
        "lastName=$lastName, " +
        "role=$role, " +
        "registrationDate=$registrationDate, " +
        "mustChangePassword=$mustChangePassword, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        const val COLUMN_PREFIX = "u_"
        const val TABLE_NAME = "noctuai_user"
    }
}
