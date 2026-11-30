package com.noctuai.standalone.service.service

import com.noctuai.auth.exceptions.UserLoginNotExistsException
import com.noctuai.auth.exceptions.UserSelfModificationException
import com.noctuai.auth.model.User
import com.noctuai.auth.service.CurrentUserService
import com.noctuai.auth.utils.UserDetailsImpl
import com.noctuai.commons.dto.PageableDTO
import com.noctuai.commons.dto.user.UserDTO
import com.noctuai.commons.dto.user.UserUpdateDTO
import com.noctuai.standalone.service.extensions.toDTO
import com.noctuai.standalone.service.extensions.toUserDTO
import com.noctuai.standalone.service.repository.UserRepository
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class UserService(
    private val userRepository: UserRepository,
    private val currentUserService: CurrentUserService
) {

    fun listUsers(page: Int?, pageSize: Int?): PageableDTO<UserDTO> {
        val pageable = if (page != null && pageSize != null) {
            Pageable.ofSize(pageSize).withPage(page)
        } else {
            Pageable.unpaged()
        }
        return userRepository.getByOrderByEmailAsc(pageable)
            .map { it.toUserDTO() }
            .toDTO()
    }

    fun getUser(email: String): UserDTO = userRepository.findByEmail(email)
        ?.toUserDTO()
        ?: throw UserLoginNotExistsException()

    fun deleteUser(email: String) {
        userRepository.findByEmail(email)
            ?.run(userRepository::delete)
            ?: throw UserLoginNotExistsException()
    }

    fun updateUser(email: String, userUpdateDTO: UserUpdateDTO): UserDTO {
        validateUserUpdateRequest(email, userUpdateDTO)
        return userRepository
            .findByEmail(email)
            ?.updateWith(userUpdateDTO)
            ?.run(userRepository::save)
            ?.toUserDTO()
            ?: throw UserLoginNotExistsException()
    }

    private fun User.updateWith(userUpdateDTO: UserUpdateDTO): User = apply {
        userUpdateDTO.firstName?.let { firstName = it }
        userUpdateDTO.lastName?.let { lastName = it }
        userUpdateDTO.role?.let { role = it }
    }

    private fun validateUserUpdateRequest(email: String, userUpdateDTO: UserUpdateDTO) {
        val currentUser = currentUserService.getCurrentUser()
        if (email == currentUser.email && !userUpdateDTO.currentUserUpdateValid(currentUser)) {
            throw UserSelfModificationException()
        }
    }

    private fun UserUpdateDTO.currentUserUpdateValid(currentUser: UserDetailsImpl) =
        role?.let { it == currentUser.role } ?: true
}
