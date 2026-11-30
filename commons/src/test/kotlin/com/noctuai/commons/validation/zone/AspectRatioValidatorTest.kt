package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import com.noctuai.commons.validation.zone.roi.AspectRatioValidator
import io.mockk.mockk
import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AspectRatioValidatorTest {
    private val tested = AspectRatioValidator()

    private val context = mockk<ConstraintValidatorContext>()

    @Test
    fun `should return true if points create square`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0),
            Point(0.5, 0.5)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should return true if points in random order create square`() {
        // Given
        val points = listOf(
            Point(0.5, 0.5),
            Point(0.0, 0.0)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should return true if points create square with some precision`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0),
            Point(0.50001, 0.5)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should return false if points do not create square`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0),
            Point(0.1, 0.5)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should return false if there are more than 2 points`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0),
            Point(0.2, 0.3),
            Point(0.4, 0.5)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should return false if there are less than 2 points`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should return false if points creates rectangular with 0 height`() {
        // Given
        val points = listOf(
            Point(0.1, 0.2),
            Point(0.3, 0.2)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should return false if all points are the same`() {
        // Given
        val points = listOf(
            Point(0.0, 0.0),
            Point(0.0, 0.0)
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }
}
