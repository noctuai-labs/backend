package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import io.mockk.mockk
import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class PointsValueValidatorTest {

    private val tested = PointsValueValidator()

    private val context = mockk<ConstraintValidatorContext>()

    @Test
    fun `should return success for valid points`() {
        // given
        val zones = listOf(
            Point(0.1, 0.4),
            Point(0.1, 0.7),
            Point(0.4, 0.6)
        )

        // When
        val result = tested.isValid(zones, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should return fail for points with value exceeding limit`() {
        // given
        val zones = listOf(
            Point(2.1, 3.4),
            Point(0.1, 0.7),
            Point(0.4, 0.6)
        )
        // When
        val result = tested.isValid(zones, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should return fail for points with negative value`() {
        // given
        val zones = listOf(
            Point(2.1, 3.4),
            Point(0.1, 0.7),
            Point(-0.4, 0.6)
        )

        // When
        val result = tested.isValid(zones, context)

        // Then
        assertFalse(result)
    }
}
