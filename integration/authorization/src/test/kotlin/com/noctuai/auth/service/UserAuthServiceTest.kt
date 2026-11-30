package com.noctuai.auth.service

import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.dto.UserLoginResult
import com.noctuai.auth.dto.UserRegistrationDTO
import com.noctuai.auth.exceptions.PasswordChangeTheSameException
import com.noctuai.auth.exceptions.UserLoginNotExistsException
import com.noctuai.auth.exceptions.UserNotAuthorizedException
import com.noctuai.auth.exceptions.UserRegistrationEmailAlreadyExistsException
import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.auth.utils.JwtTokenUtil
import com.noctuai.auth.utils.UserDetailsImpl
import com.noctuai.commons.enums.user.UserRole
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.core.AuthenticationException
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID

internal class UserAuthServiceTest {
    private val authenticationManager: AuthenticationManager = mockk()
    private val jwtTokenUtil: JwtTokenUtil = mockk()
    private val currentUserService: CurrentUserService = mockk()
    private val userAuthRepository: UserAuthRepository = mockk {
        every { save(any()) } returnsArgument 0
    }
    private val passwordEncoder: PasswordEncoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()

    private val tested: UserAuthService = UserAuthService(
        userAuthRepository = userAuthRepository,
        authenticationManager = authenticationManager,
        jwtTokenUtil = jwtTokenUtil,
        passwordEncoder = passwordEncoder,
        currentUserService = currentUserService
    )

    @Test
    fun `should register user`() {
        // Given
        val userRegistration = UserRegistrationDTO(
            email = "email@example.com",
            firstName = "Imie",
            lastName = "Nazwisko",
            password = "strong_password",
            role = UserRole.GUEST,
            mustChangePassword = false
        )
        every { userAuthRepository.existsByEmail(userRegistration.email) } returns false

        // When
        val result = tested.registerUser(userRegistration)

        // Then
        assertThat(result.email).isEqualTo(userRegistration.email)
        assertThat(result.mustChangePassword).isEqualTo(userRegistration.mustChangePassword)
    }

    @Test
    fun `should throw UserRegistrationEmailAlreadyExistsException exception if email already exists`() {
        // Given
        val userRegistration = UserRegistrationDTO(
            email = "email@example.com",
            firstName = "Imie",
            lastName = "Nazwisko",
            password = "strong_password",
            role = UserRole.GUEST,
            mustChangePassword = false
        )
        every { userAuthRepository.existsByEmail(userRegistration.email) } returns true

        // When Then
        assertThrows<UserRegistrationEmailAlreadyExistsException> {
            tested.registerUser(userRegistration)
        }
    }

    @Test
    fun `should change user's password`() {
        // Given
        val oldPassword = "OldPassword"
        val email = "email@example.com"
        val newPassword = "NewPassword"
        val mockedUser = User(
            email = email,
            firstName = "Imie",
            lastName = "Nazwisko",
            role = UserRole.GUEST,
            passwordHash = passwordEncoder.encode(oldPassword),
            mustChangePassword = true
        )
        every { userAuthRepository.findByEmail(email) } returns mockedUser

        // When
        val result = tested.changePassword(email, newPassword, false)

        // Then
        assertThat(result.email).isEqualTo(email)
        assertThat(result.mustChangePassword).isFalse()
        verify(exactly = 1) { userAuthRepository.save(match { passwordEncoder.matches(newPassword, it.passwordHash) }) }
    }

    @Test
    fun `should throw UserLoginNotExistsException exception if user with email does not exist`() {
        // Given
        val email = "email@example.com"
        val newPassword = "NewPassword"
        every { userAuthRepository.findByEmail(email) } returns null

        // When Then
        assertThrows<UserLoginNotExistsException> {
            tested.changePassword(email, newPassword)
        }
    }

    @Test
    fun `should throw PasswordChangeTheSameException exception if password is same as previous`() {
        // Given
        val singlePassword = "SamePassword"
        val email = "email@example.com"
        every { userAuthRepository.findByEmail(email) } returns User(
            email = email,
            firstName = "Imie",
            lastName = "Nazwisko",
            role = UserRole.GUEST,
            passwordHash = passwordEncoder.encode(singlePassword),
            mustChangePassword = true
        )

        // When Then
        assertThrows<PasswordChangeTheSameException> {
            tested.changePassword(email, singlePassword)
        }
    }

    @Test
    fun `should return jwt token when login credentials are valid`() {
        // Given
        val userLoginDTO = UserLoginDTO("test@example.com", "password")
        val mustChangePassword = false
        val userDetails = UserDetailsImpl(
            id = UUID.randomUUID(),
            email = userLoginDTO.email,
            firstName = "test",
            lastName = "test",
            password = "PasswordHash",
            role = UserRole.GUEST,
            mustChangePassword = mustChangePassword
        )
        val jwt = "jwtTokenString"
        every { authenticationManager.authenticate(any()).principal } returns userDetails
        every { jwtTokenUtil.generateJwtToken(userDetails) } returns jwt
        val expectedResult = UserLoginResult(jwtToken = jwt, mustChangePassword = mustChangePassword)

        // When
        val result = tested.loginUser(userLoginDTO)

        // Then
        assertThat(result).isEqualTo(expectedResult)
    }

    @Test
    fun `should throw AuthenticationException when credentials are invalid`() {
        // Given
        val userLoginDTO = UserLoginDTO("test@example.com", "badpassword")
        every { authenticationManager.authenticate(any()) } throws object : AuthenticationException("test") {}

        // When Then
        assertThrows<AuthenticationException> {
            tested.loginUser(userLoginDTO)
        }
    }

    @Test
    fun `should change authenticated user's password`() {
        // Given
        val email = "test@example.com"
        val oldPassword = "oldPassword"
        val newPassword = "newPassword"
        val userDetails = UserDetailsImpl(
            id = UUID.randomUUID(),
            email = email,
            firstName = "test",
            lastName = "test",
            password = "PasswordHash",
            role = UserRole.GUEST,
            mustChangePassword = false
        )
        val mockedUser = User(
            email = email,
            firstName = "Imie",
            lastName = "Nazwisko",
            role = UserRole.GUEST,
            passwordHash = passwordEncoder.encode(oldPassword),
            mustChangePassword = true
        )
        val jwt = "jwtTokenString"
        every { jwtTokenUtil.generateJwtToken(userDetails) } returns jwt
        every { currentUserService.getCurrentUser() } returns userDetails
        every { userAuthRepository.findByEmail(email) } returns mockedUser

        // When
        tested.changeCurrentUserPassword(newPassword = newPassword)

        // Then
        verify(exactly = 1) {
            userAuthRepository.save(
                match {
                    it.email == email && passwordEncoder.matches(newPassword, it.passwordHash)
                }
            )
        }
    }

    @Test
    fun `should throw UserNotAuthorizedException for changeCurrentUserPassword when user is unauthorized`() {
        // Given
        val newPassword = "newPassword"
        every { currentUserService.getCurrentUser() } throws UserNotAuthorizedException()

        // When Then
        assertThrows<UserNotAuthorizedException> {
            tested.changeCurrentUserPassword(newPassword = newPassword)
        }
    }
}
