package com.noctuai.commons.validation.zone

import com.noctuai.commons.utils.collection.SQUARE_AS_POINTS
import com.noctuai.commons.validation.zone.utils.createConstraintViolationWithCustomMessage
import io.mockk.every
import io.mockk.mockk
import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.util.Collections

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class ZoneNumberValidatorTest {

    private val tested = ZonesNumberValidator()

    private val context = mockk<ConstraintValidatorContext>()

    @BeforeEach
    fun setUp() {
        every { context.createConstraintViolationWithCustomMessage(any()) } returns mockk()
    }

    @Test
    fun `should return true if zones number is within defined range`() {
        // Given
        val zones = Collections.nCopies(10, SQUARE_AS_POINTS)
        tested.initialize(
            ZonesNumberValid(
                maxZonesCount = 10
            )
        )

        // When
        val result = tested.isValid(zones, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should return false if zones number exceeds defined range`() {
        // Given
        val zones = Collections.nCopies(11, SQUARE_AS_POINTS)
        tested.initialize(
            ZonesNumberValid(
                maxZonesCount = 10
            )
        )

        // When
        val result = tested.isValid(zones, context)

        // Then
        assertFalse(result)
    }
}
