package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.collection.SQUARE_AS_POINTS
import io.mockk.mockk
import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ZoneIntersectionValidatorTest {

    private val tested = ZoneIntersectionValidator()

    private val context = mockk<ConstraintValidatorContext>()

    @Test
    fun `should fail for one of the zones having one self-intersecting point`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.3, 0.1),
                    Point(0.1, 0.3),
                    Point(0.3, 0.3)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should fail for segment with part of it overlapping with other segment`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.4, 0.1),
                    Point(0.3, 0.3),
                    Point(0.7, 0.1),
                    Point(0.4, 0.4),
                    Point(0.7, 0.4)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should fail for segment with it overlapping with other segment`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.7, 0.1),
                    Point(0.2, 0.1),
                    Point(0.6, 0.1),
                    Point(0.6, 0.4),
                    Point(0.2, 0.4)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should succeed for one segment`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.4, 0.1)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertTrue(result)
    }

    @Test
    fun `should fail for second segment being contained in first segment`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.4, 0.1),
                    Point(0.3, 0.1)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should fail for first segment being contained in second segment`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.2, 0.2),
                    Point(0.4, 0.2),
                    Point(0.1, 0.2)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should fail for two equal segments`() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.2, 0.1),
                    Point(0.8, 0.1),
                    Point(0.2, 0.1),
                    Point(0.8, 0.1),
                    Point(0.9, 0.4),
                    Point(0.2, 0.4)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should fail for one of the zones being polygon with multiple self-intersecting points `() {
        // Given
        val points = listOf(
            Zone(
                listOf(
                    Point(0.5, 0.1),
                    Point(0.7, 0.5),
                    Point(0.9, 0.1),
                    Point(0.5, 0.3),
                    Point(0.3, 0.2),
                    Point(0.4, 0.2),
                    Point(0.6, 0.4),
                    Point(0.5, 0.2)
                )
            ),
            SQUARE_AS_POINTS,
            SQUARE_AS_POINTS
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertFalse(result)
    }

    @Test
    fun `should succeed for all zones not self-intersecting`() {
        // Given
        val points = listOf(
            SQUARE_AS_POINTS,
            Zone(
                listOf(
                    Point(0.1, 0.1),
                    Point(0.8, 0.1),
                    Point(0.4, 0.3),
                    Point(0.9, 0.3),
                    Point(0.9, 0.7),
                    Point(0.8, 0.8),
                    Point(0.5, 0.7),
                    Point(0.4, 0.5),
                    Point(0.1, 0.5)
                )
            )
        )

        // When
        val result = tested.isValid(points, context)

        // Then
        assertTrue(result)
    }
}
