package com.noctuai.standalone.service.repository

import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component

@Component
interface UserRepository : UserAuthRepository {

    fun getByOrderByEmailAsc(pageable: Pageable): Page<User>
}
