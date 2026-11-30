package com.noctuai.eventprocessor.extensions

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.eventprocessor.sources.TelemetryExtensionsTestSources
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.RecursiveComparisonAssert
import org.assertj.core.data.Offset
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import kotlin.math.abs

private const val ALLOWED_FLOATING_POINT_OFFSET = 0.0000001f

@TestInstance(Lifecycle.PER_CLASS)
class TelemetryExtensionsTest {

    @ParameterizedTest
    @MethodSource("areaSource")
    fun `should return proper area of bounding box`(boundingBox: TelemetryBoundingBoxDTO, expectedArea: Float) {
        // When
        val area = boundingBox.area

        // Then
        assertThat(area).isCloseTo(expectedArea, Offset.offset(ALLOWED_FLOATING_POINT_OFFSET))
    }

    @ParameterizedTest
    @MethodSource("nonOverlappingSource")
    fun `should return overlapping area of 0 for non-overlapping rectangles`(
        first: TelemetryBoundingBoxDTO,
        second: TelemetryBoundingBoxDTO
    ) {
        // When
        val overlappingArea = first.overlappingArea(second)

        // Then
        assertThat(overlappingArea).isZero
    }

    @ParameterizedTest
    @MethodSource("overlappingSource")
    fun `should symmetrically return proper overlapping area for overlapping rectangles`(
        firstBoundingBoxDTO: TelemetryBoundingBoxDTO,
        secondBoundingBoxDTO: TelemetryBoundingBoxDTO,
        expectedArea: Float
    ) {
        // When
        val overlappingAreaOnFirst = firstBoundingBoxDTO.overlappingArea(secondBoundingBoxDTO)
        val overlappingAreaOnSecond = secondBoundingBoxDTO.overlappingArea(firstBoundingBoxDTO)

        // Then
        assertThat(overlappingAreaOnFirst).isEqualTo(overlappingAreaOnSecond)
        assertThat(overlappingAreaOnFirst).isCloseTo(expectedArea, Offset.offset(ALLOWED_FLOATING_POINT_OFFSET))
    }

    @ParameterizedTest
    @MethodSource("bottomCenterSource")
    fun `should return proper bottom center of bounding box`(
        boundingBox: TelemetryBoundingBoxDTO,
        expectedBottomCenter: TelemetryPointDTO
    ) {
        // When
        val bottomCenter = boundingBox.bottomCenter

        // Then
        assertThat(bottomCenter)
            .usingRecursiveComparison()
            .withEqualsForType<Float> { first, second -> abs(first - second) <= ALLOWED_FLOATING_POINT_OFFSET }
            .isEqualTo(expectedBottomCenter)
    }

    private fun areaSource() = TelemetryExtensionsTestSources.areaSource()
    private fun bottomCenterSource() = TelemetryExtensionsTestSources.bottomCenterSource()
    private fun nonOverlappingSource() = TelemetryExtensionsTestSources.nonOverlappingSource()
    private fun overlappingSource() = TelemetryExtensionsTestSources.overlappingSource()
}

private inline fun <reified T> RecursiveComparisonAssert<*>.withEqualsForType(
    noinline equals: (T, T) -> Boolean
): RecursiveComparisonAssert<*> = withEqualsForType(equals, T::class.java)
