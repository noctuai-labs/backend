package com.noctuai.auth.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(PER_CLASS)
class PasswordRequirementsValidatorTest {

    private val tested = PasswordRequirementsValidator()

    @ParameterizedTest
    @MethodSource("source")
    fun `should return proper validation result for password`(input: PasswordValidatorInput) {
        // When
        val result = tested.isValid(input.password, null)

        // Then
        assertThat(result).isEqualTo(input.expectedResult)
    }

    private fun source() = listOf(
        named("valid", PasswordValidatorInput("Password123", true)),
        named("invalid - too short", PasswordValidatorInput("Pass123", false)),
        named("invalid - no lowercase letter", PasswordValidatorInput("PASSWORD123", false)),
        named("invalid - no uppercase letter", PasswordValidatorInput("password123", false)),
        named("invalid- no digits", PasswordValidatorInput("Password", false))
    )

    data class PasswordValidatorInput(
        val password: String,
        val expectedResult: Boolean
    )
}
