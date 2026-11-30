package com.noctuai.persistence.model.analytics.converters

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

internal class ZoneConverterTest {

    @Nested
    inner class ZoneListConverterTest {
        private val zoneListConverter = ZoneListConverter()

        @Test
        fun `should convert list of points to string`() {
            // Given
            val points = listOf(
                Zone(
                    listOf(
                        Point(0.0, 0.0),
                        Point(1.0, 0.0),
                        Point(1.0, 1.0),
                        Point(0.0, 1.0)
                    )
                ),
                Zone(
                    listOf(
                        Point(0.0, 0.0),
                        Point(1.0, 0.0),
                        Point(1.0, 1.0),
                        Point(0.0, 1.0)
                    )
                )
            )

            // When
            val result = zoneListConverter.convertToDatabaseColumn(points)

            // Then
            val expected = "0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0~0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0"
            assertEquals(expected, result)
        }

        @Test
        fun `should convert empty list to empty string`() {
            // Given
            val points = emptyList<Zone>()

            // When
            val result = zoneListConverter.convertToDatabaseColumn(points)

            // Then
            assertEquals("", result)
        }

        @Test
        fun `should convert string to list of enums`() {
            // Given
            val dbValue = "0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0~0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0"

            // When
            val result = zoneListConverter.convertToEntityAttribute(dbValue)

            // Then
            val points = listOf(
                Zone(
                    listOf(
                        Point(0.0, 0.0),
                        Point(1.0, 0.0),
                        Point(1.0, 1.0),
                        Point(0.0, 1.0)
                    )
                ),
                Zone(
                    listOf(
                        Point(0.0, 0.0),
                        Point(1.0, 0.0),
                        Point(1.0, 1.0),
                        Point(0.0, 1.0)
                    )
                )
            )
            assertEquals(points, result)
        }

        @Test
        fun `should convert empty string to empty list`() {
            // Given
            val dbValue = ""

            // When
            val result = zoneListConverter.convertToEntityAttribute(dbValue)

            // Then
            assertEquals(emptyList<Zone>(), result)
        }
    }

    @Nested
    inner class SingleZoneConverterTest {
        private val singleZoneConverter = SingleZoneConverter()

        @Test
        fun `should convert single zone to string`() {
            // Given
            val zone = Zone(
                listOf(
                    Point(0.0, 0.0),
                    Point(1.0, 0.0),
                    Point(1.0, 1.0),
                    Point(0.0, 1.0)
                )
            )

            // When
            val result = singleZoneConverter.convertToDatabaseColumn(zone)

            // Then
            val expected = "0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0"
            assertEquals(expected, result)
        }

        @Test
        fun `should convert db string to Zone object`() {
            // Given
            val dbValue = "0.0;0.0|1.0;0.0|1.0;1.0|0.0;1.0"
            val expectedZone = Zone(
                listOf(
                    Point(0.0, 0.0),
                    Point(1.0, 0.0),
                    Point(1.0, 1.0),
                    Point(0.0, 1.0)
                )
            )

            // When
            val result = singleZoneConverter.convertToEntityAttribute(dbValue)

            // Then
            assertEquals(expectedZone, result)
        }
    }
}
