package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.collection.SQUARE_AS_POINTS
import com.noctuai.commons.validation.zone.roi.RoiPointsCountValid
import com.noctuai.commons.validation.zone.roi.RoiPointsCountValidator
import com.noctuai.commons.validation.zone.utils.createConstraintViolationWithCustomMessage
import io.mockk.every
import io.mockk.mockk
import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class ZonePointsCountValidatorTest {

    private val defaultValidatorUnderTest = ZonePointsCountValidator()

    private val diagonalValidatorUnderTest = RoiPointsCountValidator()

    private val context = mockk<ConstraintValidatorContext>()

    @BeforeEach
    fun setUp() {
        every { context.createConstraintViolationWithCustomMessage(any()) } returns mockk()
    }

    @ParameterizedTest
    @MethodSource("generateZonesTestInput")
    fun `should correctly validate if points number is within defined range`(testInput: ZonePointCountTestData) {
        // Given
        defaultValidatorUnderTest.initialize(
            ZonePointsCountValid(
                zoneMaximumPointCount = 14,
                zoneMinimumPointCount = 3
            )
        )

        // When
        val result = defaultValidatorUnderTest.isValid(testInput.zones, context)

        // Then
        assertEquals(result, testInput.isValid)
    }

    @ParameterizedTest
    @MethodSource("generateDiagonalTestInput")
    fun `should correctly validate if points and zone number are correct for diagonal`(testInput: RoiPointTestData) {
        // Given
        diagonalValidatorUnderTest.initialize(RoiPointsCountValid())

        // When
        val result = diagonalValidatorUnderTest.isValid(testInput.zones, context)

        // Then
        assertEquals(result, testInput.isValid)
    }

    data class ZonePointCountTestData(
        val isValid: Boolean,
        val zones: List<Zone>
    )

    private fun generateZonesTestInput() = listOf(
        ZonePointCountTestData(
            isValid = true,
            zones = listOf(
                Zone(
                    listOf(
                        Point(0.1, 0.4),
                        Point(0.2, 0.3),
                        Point(0.3, 0.3),
                        Point(0.4, 0.2),
                        Point(0.5, 0.2),
                        Point(0.6, 0.1),
                        Point(0.7, 0.2),
                        Point(0.6, 0.3),
                        Point(0.7, 0.4),
                        Point(0.5, 0.4),
                        Point(0.4, 0.5),
                        Point(0.3, 0.5),
                        Point(0.2, 0.6),
                        Point(0.1, 0.5)
                    )
                ),
                SQUARE_AS_POINTS,
                Zone(
                    listOf(
                        Point(0.9, 0.7),
                        Point(0.9, 0.6),
                        Point(1.0, 0.6)
                    )
                )
            )
        ),
        ZonePointCountTestData(
            isValid = false,
            zones = listOf(
                Zone(
                    listOf(
                        Point(0.1, 0.4),
                        Point(0.2, 0.3),
                        Point(0.3, 0.3),
                        Point(0.4, 0.2),
                        Point(0.5, 0.2),
                        Point(0.6, 0.1),
                        Point(0.7, 0.2),
                        Point(0.6, 0.3),
                        Point(0.7, 0.4),
                        Point(0.5, 0.4),
                        Point(0.4, 0.5),
                        Point(0.3, 0.5),
                        Point(0.2, 0.6),
                        Point(0.1, 0.6),
                        Point(0.2, 0.5)
                    )
                ),
                SQUARE_AS_POINTS,
                Zone(
                    listOf(
                        Point(0.9, 0.7),
                        Point(0.9, 0.6),
                        Point(1.0, 0.6)
                    )
                )
            )
        ),
        ZonePointCountTestData(
            isValid = false,
            zones = listOf(
                SQUARE_AS_POINTS,
                Zone(
                    listOf(
                        Point(0.9, 0.7),
                        Point(0.9, 0.6)
                    )
                )
            )
        )
    )

    data class RoiPointTestData(
        val isValid: Boolean,
        val zones: List<Point>
    )

    private fun generateDiagonalTestInput() = listOf(
        RoiPointTestData(
            isValid = true,
            zones =
            listOf(
                Point(0.0, 0.0),
                Point(1.0, 1.0)
            )
        ),
        RoiPointTestData(
            isValid = false,
            zones =
            listOf(
                Point(0.0, 0.0),
                Point(0.4, 0.3),
                Point(1.0, 1.0)
            )
        ),
        RoiPointTestData(
            isValid = false,
            zones =
            listOf(
                Point(0.0, 0.0)
            )
        )
    )
}
