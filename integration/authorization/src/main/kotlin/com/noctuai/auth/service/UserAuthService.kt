package com.noctuai.auth.service

import com.noctuai.auth.dto.UserAuthDTO
import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.dto.UserLoginResult
import com.noctuai.auth.dto.UserRegistrationDTO
import com.noctuai.auth.exceptions.PasswordChangeTheSameException
import com.noctuai.auth.exceptions.UserLoginNotExistsException
import com.noctuai.auth.exceptions.UserRegistrationEmailAlreadyExistsException
import com.noctuai.auth.extensions.toUserAuthDTO
import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.auth.utils.JwtTokenUtil
import com.noctuai.auth.utils.UserDetailsImpl
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class UserAuthService(
    private val userAuthRepository: UserAuthRepository,
    private val authenticationManager: AuthenticationManager,
    private val jwtTokenUtil: JwtTokenUtil,
    private val passwordEncoder: PasswordEncoder,
    private val currentUserService: CurrentUserService
) {

    fun loginUser(userLoginDTO: UserLoginDTO): UserLoginResult {
        val authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken(userLoginDTO.email, userLoginDTO.password)
        )
        val userDetails = authentication.principal as UserDetailsImpl
        val jwtToken = jwtTokenUtil.generateJwtToken(userDetails)
        return UserLoginResult(
            jwtToken = jwtToken,
            mustChangePassword = userDetails.mustChangePassword
        )
    }

    fun registerUser(userRegistration: UserRegistrationDTO): UserAuthDTO {
        if (userAuthRepository.existsByEmail(userRegistration.email)) {
            throw UserRegistrationEmailAlreadyExistsException()
        }

        return userAuthRepository.save(
            User(
                email = userRegistration.email,
                firstName = userRegistration.firstName,
                lastName = userRegistration.lastName,
                role = userRegistration.role,
                passwordHash = passwordEncoder.encode(userRegistration.password),
                mustChangePassword = userRegistration.mustChangePassword
            )
        ).toUserAuthDTO()
    }

    fun changePassword(email: String, newPassword: String, mustChangePassword: Boolean = false): UserAuthDTO {
        val user = userAuthRepository.findByEmail(email) ?: throw UserLoginNotExistsException()

        if (passwordEncoder.matches(newPassword, user.passwordHash)) {
            throw PasswordChangeTheSameException()
        }
        user.passwordHash = passwordEncoder.encode(newPassword)
        user.mustChangePassword = mustChangePassword
        return userAuthRepository.save(user).toUserAuthDTO()
    }

    fun changeCurrentUserPassword(newPassword: String): UserAuthDTO {
        val currentUser = currentUserService.getCurrentUser()
        return changePassword(email = currentUser.email, newPassword = newPassword)
    }
}
