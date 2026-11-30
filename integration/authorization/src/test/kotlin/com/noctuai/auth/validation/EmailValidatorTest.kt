package com.noctuai.auth.validation

import com.noctuai.auth.exceptions.EmailValidationException
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class EmailValidatorTest {

    private val tested = EmailValidator()

    @Test
    fun `should return true when email is valid`() {
        // Given
        val email = "test@example.com"

        // When
        val result = tested.isValid(email, null)

        // Then
        Assertions.assertTrue(result)
    }

    @Test
    fun `should return true when email is valid and have custom domain`() {
        // Given
        val email = "test@testing.example.com"

        // When
        val result = tested.isValid(email, null)

        // Then
        Assertions.assertTrue(result)
    }

    @Test
    fun `should return true when email is valid and have valid signs in name`() {
        // Given
        val email = "test.a_b-c@testing.example.com"

        // When
        val result = tested.isValid(email, null)

        // Then
        Assertions.assertTrue(result)
    }

    @Test
    fun `should throw EmailValidationException when email has no @`() {
        // Given
        val email = "testexample.com"

        // When Then
        Assertions.assertThrows(EmailValidationException::class.java) {
            tested.isValid(email, null)
        }
    }

    @Test
    fun `should throw EmailValidationException when email does not have name part`() {
        // Given
        val email = "@example.com"

        // When Then
        Assertions.assertThrows(EmailValidationException::class.java) {
            tested.isValid(email, null)
        }
    }

    @Test
    fun `should throw EmailValidationException when email does not have domain part`() {
        // Given
        val email = "test@"

        // When Then
        Assertions.assertThrows(EmailValidationException::class.java) {
            tested.isValid(email, null)
        }
    }
}
