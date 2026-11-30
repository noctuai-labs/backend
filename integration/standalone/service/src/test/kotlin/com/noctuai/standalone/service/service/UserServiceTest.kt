package com.noctuai.standalone.service.service

import com.noctuai.auth.exceptions.UserLoginNotExistsException
import com.noctuai.auth.exceptions.UserSelfModificationException
import com.noctuai.auth.model.User
import com.noctuai.auth.service.CurrentUserService
import com.noctuai.auth.utils.UserDetailsImpl
import com.noctuai.commons.dto.user.UserUpdateDTO
import com.noctuai.commons.enums.user.UserRole
import com.noctuai.standalone.service.repository.UserRepository
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import kotlin.math.ceil

internal class UserServiceTest {
    private val userRepository: UserRepository = mockk()
    private val currentUserService: CurrentUserService = mockk()

    private val tested = UserService(userRepository, currentUserService)

    @Nested
    inner class GetUser {

        @Test
        fun `should return user by email`() {
            // Given
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = UserRole.ADMINISTRATOR,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            every { userRepository.findByEmail(entity.email) } returns entity

            // When
            val result = tested.getUser(entity.email)

            // Then
            Assertions.assertEquals(entity.email, result.email)
            Assertions.assertEquals(entity.firstName, result.firstName)
            Assertions.assertEquals(entity.lastName, result.lastName)
            Assertions.assertEquals(entity.role, result.role)
        }

        @Test
        fun `should throw UserLoginNotExistsException if user with email not exists`() {
            // Given
            val email = "test@example.com"
            every { userRepository.findByEmail(email) } returns null

            // When Then
            Assertions.assertThrows(UserLoginNotExistsException::class.java) {
                tested.getUser(email)
            }
        }
    }

    @Nested
    inner class ListUsers {

        @Test
        fun `should return users list as PageableDTO with UserDTOs`() {
            // Given
            val pageSize = 3
            val pageNumber = 0
            val pageable = Pageable.ofSize(pageSize).withPage(pageNumber)
            val entities = List(5) {
                User(
                    email = "test$it@example.com",
                    firstName = "Imie$it",
                    lastName = "Nazwisko",
                    role = UserRole.GUEST,
                    passwordHash = "PasswordHash",
                    mustChangePassword = true
                )
            }.shuffled()
            every { userRepository.getByOrderByEmailAsc(pageable) } returns PageImpl(
                entities.sortedBy { it.email }.take(pageSize),
                pageable,
                entities.size.toLong()
            )

            // When
            val result = tested.listUsers(pageNumber, pageSize)

            // Then
            val expectedEntities = entities.sortedBy { it.email }.take(pageSize)
            Assertions.assertEquals(expectedEntities.size, result.items.size)
            result.items.forEach { item ->
                val expectedEntity = expectedEntities.find { it.email == item.email }.let {
                    Assertions.assertNotNull(it)
                    it!!
                }
                Assertions.assertEquals(expectedEntity.firstName, item.firstName)
                Assertions.assertEquals(expectedEntity.lastName, item.lastName)
                Assertions.assertEquals(expectedEntity.role, item.role)
            }

            Assertions.assertTrue(result.first)
            Assertions.assertFalse(result.last)
            Assertions.assertEquals(pageSize, result.pageSize)
            Assertions.assertEquals(pageNumber, result.pageNumber)
            Assertions.assertEquals(ceil(entities.size.toDouble() / pageSize).toInt(), result.totalPages)
            Assertions.assertEquals(entities.size.toLong(), result.totalElements)
        }
    }

    @Nested
    inner class DeleteUser {

        @Test
        fun `should delete user`() {
            // Given
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = UserRole.GUEST,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            every { userRepository.findByEmail(entity.email) } returns entity
            justRun { userRepository.delete(entity) }

            // When
            tested.deleteUser(entity.email)

            // Then
            verify(exactly = 1) { userRepository.delete(entity) }
        }

        @Test
        fun `throw UserLoginNotExistsException when user with email not exists`() {
            // Given
            val email = "test@example.com"
            every { userRepository.findByEmail(email) } returns null

            // When Then
            Assertions.assertThrows(UserLoginNotExistsException::class.java) {
                tested.deleteUser(email)
            }
        }
    }

    @Nested
    inner class UpdateUser {

        @Test
        fun `should update other user`() {
            // Given
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = UserRole.GUEST,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            val update = UserUpdateDTO(
                firstName = "NoweImie",
                lastName = "NoweNazwisko",
                role = UserRole.ADMINISTRATOR
            )
            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns "test2@example.com"
            }
            every { userRepository.findByEmail(entity.email) } returns entity
            every { userRepository.save(any()) } returnsArgument 0

            // When
            val result = tested.updateUser(entity.email, update)

            // Then
            Assertions.assertEquals(update.firstName, result.firstName)
            Assertions.assertEquals(update.lastName, result.lastName)
            Assertions.assertEquals(update.role, result.role)
        }

        @Test
        fun `should update only provided fields`() {
            // Given
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = UserRole.GUEST,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            val update = UserUpdateDTO(
                firstName = "NoweImie"
            )
            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns "test2@example.com"
            }
            every { userRepository.findByEmail(entity.email) } returns entity
            every { userRepository.save(any()) } returnsArgument 0

            // When
            val result = tested.updateUser(entity.email, update)

            // Then
            Assertions.assertEquals(update.firstName, result.firstName)
            Assertions.assertEquals(entity.lastName, result.lastName)
            Assertions.assertEquals(entity.role, result.role)
        }

        @Test
        fun `throw UserLoginNotExistsException when user with email not exists`() {
            // Given
            val email = "test@example.com"
            val update = UserUpdateDTO("newName", "newLastName")
            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns email
            }
            every { userRepository.findByEmail(email) } returns null

            // When Then
            Assertions.assertThrows(UserLoginNotExistsException::class.java) {
                tested.updateUser(email, update)
            }
        }

        @Test
        fun `should update user when updating current user without prohibited fields`() {
            // Given
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = UserRole.GUEST,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            val update = UserUpdateDTO("newName", "newLastName")

            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns entity.email
            }
            every { userRepository.findByEmail(entity.email) } returns entity
            every { userRepository.save(any()) } returnsArgument 0

            // When
            val result = tested.updateUser(entity.email, update)

            // Then
            Assertions.assertEquals(update.firstName, result.firstName)
            Assertions.assertEquals(update.lastName, result.lastName)
            Assertions.assertEquals(entity.role, result.role)
        }

        @Test
        fun `should update user when updating current user without modifying prohibited fields`() {
            // Given
            val role = UserRole.GUEST
            val entity = User(
                email = "test@example.com",
                firstName = "Imie",
                lastName = "Nazwisko",
                role = role,
                passwordHash = "PasswordHash",
                mustChangePassword = true
            )
            val update = UserUpdateDTO("newName", "newLastName", role)

            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns entity.email
                every { it.role } returns entity.role
            }
            every { userRepository.findByEmail(entity.email) } returns entity
            every { userRepository.save(any()) } returnsArgument 0

            // When
            val result = tested.updateUser(entity.email, update)

            // Then
            Assertions.assertEquals(update.firstName, result.firstName)
            Assertions.assertEquals(update.lastName, result.lastName)
            Assertions.assertEquals(entity.role, result.role)
        }

        @Test
        fun `should throw UserSelfModificationException when updating current user with prohibited field`() {
            // Given
            val email = "test@example.com"
            val currentRole = UserRole.GUEST
            val update = UserUpdateDTO("newName", "newLastName", UserRole.ADMINISTRATOR)

            every { currentUserService.getCurrentUser() } returns mockk<UserDetailsImpl>(relaxed = true).also {
                every { it.email } returns email
                every { it.role } returns currentRole
            }

            // When Then
            Assertions.assertThrows(UserSelfModificationException::class.java) {
                tested.updateUser(email, update)
            }
        }
    }
}
