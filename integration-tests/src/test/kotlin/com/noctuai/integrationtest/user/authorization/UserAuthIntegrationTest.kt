package com.noctuai.integrationtest.user.authorization

import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.dto.UserRegistrationDTO
import com.noctuai.auth.model.User
import com.noctuai.auth.repository.UserAuthRepository
import com.noctuai.commons.enums.user.UserRole
import com.noctuai.integrationtest.collection.VALID_USER_PASSWORD
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.testbase.SecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.integrationtest.util.jwtToken
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.TestPropertySource

@TestPropertySource(properties = ["test-application.mock-license-service=true"])
class UserAuthIntegrationTest(
    fullIntegrationSetup: FullIntegrationSetup,
    private val userAuthRepository: UserAuthRepository,
    private val passwordEncoder: PasswordEncoder
) : SecuredIntegrationTest(fullIntegrationSetup) {

    @ParameterizedTest
    @MethodSource("registrationTestInputs")
    fun `should correctly allow or forbid registering new User according to role`(
        input: UserAuthIntegrationTestInput
    ) {
        // Given
        val existingUserEntity = prepareExistingUser(input.userRole, VALID_USER_PASSWORD)
            .run(userAuthRepository::save)
        val loginDTO = UserLoginDTO(existingUserEntity.email, VALID_USER_PASSWORD)
        val requestBody = prepareUserRegistrationDTO()
        val token = RestCalls.loginAndRetrieveJwtToken(loginDTO)

        // Expect
        Given {
            contentType(ContentType.JSON)
            body(requestBody)
            jwtToken(token)
        } When {
            post("/user/auth/register")
        } Then {
            status(input.expectedStatus)
        }
    }

    @Test
    fun `should return 400 BAD Request when trying to register user with password not meeting requirements`() {
        // Given
        val existingUserEntity = prepareExistingUser(UserRole.ADMINISTRATOR, VALID_USER_PASSWORD)
            .run(userAuthRepository::save)
        val loginDTO = UserLoginDTO(existingUserEntity.email, VALID_USER_PASSWORD)
        val requestBody = prepareUserRegistrationDTO(password = "incorrectPassword")
        val token = RestCalls.loginAndRetrieveJwtToken(loginDTO)

        // Expect
        Given {
            contentType(ContentType.JSON)
            body(requestBody)
            jwtToken(token)
        } When {
            post("/user/auth/register")
        } Then {
            status(HttpStatus.BAD_REQUEST)
        }
    }

    @Test
    fun `should list correctly streams when logged in`() {
        // Given
        val existingUserEntity = prepareExistingUser(UserRole.GUEST, VALID_USER_PASSWORD)
        val loginDTO = UserLoginDTO(existingUserEntity.email, VALID_USER_PASSWORD)
        userAuthRepository.save(existingUserEntity)
        val token = RestCalls.loginAndRetrieveJwtToken(loginDTO)

        // Expect
        Given {
            contentType(ContentType.JSON)
            jwtToken(token)
        } When {
            get("/stream")
        } Then {
            status(HttpStatus.OK)
        }
    }

    @Test
    fun `should fail listing streams when not logged in`() {
        // Expect
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/stream")
        } Then {
            status(HttpStatus.UNAUTHORIZED)
        }
    }

    private fun registrationTestInputs() = listOf(
        UserAuthIntegrationTestInput(
            userRole = UserRole.ADMINISTRATOR,
            expectedStatus = HttpStatus.OK
        ),
        UserAuthIntegrationTestInput(
            userRole = UserRole.GUEST,
            expectedStatus = HttpStatus.FORBIDDEN
        )
    )

    data class UserAuthIntegrationTestInput(
        val userRole: UserRole,
        val expectedStatus: HttpStatus
    )

    private fun prepareExistingUser(userRole: UserRole, password: String) = User(
        email = "testExistingUser@testEmail.com",
        firstName = "testExistingUserFirstName",
        lastName = "testExistingLastName",
        role = userRole,
        passwordHash = passwordEncoder.encode(password),
        mustChangePassword = false
    )

    private fun prepareUserRegistrationDTO(password: String = VALID_USER_PASSWORD) = UserRegistrationDTO(
        email = "testNewUser@testEmail.com",
        firstName = "testNewUserFirstName",
        lastName = "testNewUserLastName",
        password = password,
        role = UserRole.GUEST,
        mustChangePassword = true
    )
}
