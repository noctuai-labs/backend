package com.noctuai.persistence.model.analytics.converters

import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.enumSetOf
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

internal class PPETrackedItemsConverterTest {
    private val tested = PPETrackedItemsConverter()

    @Test
    fun `should convert list of enums to string`() {
        // Given
        val trackedItems = enumSetOf(PPETrackedItem.VEST, PPETrackedItem.HARD_HAT)

        // When
        val result = tested.convertToDatabaseColumn(trackedItems)

        // Then
        val expected = "${PPETrackedItem.VEST}|${PPETrackedItem.HARD_HAT}"
        Assertions.assertEquals(expected, result)
    }

    @Test
    fun `should convert empty list to empty string`() {
        // Given
        val trackedItems = emptySet<PPETrackedItem>()

        // When
        val result = tested.convertToDatabaseColumn(trackedItems)

        // Then
        Assertions.assertEquals("", result)
    }

    @Test
    fun `should convert string to list of enums`() {
        // Given
        val dbValue = "${PPETrackedItem.VEST}|${PPETrackedItem.HARD_HAT}"

        // When
        val result = tested.convertToEntityAttribute(dbValue)

        // Then
        val expected = enumSetOf(PPETrackedItem.VEST, PPETrackedItem.HARD_HAT)
        Assertions.assertEquals(expected, result)
    }

    @Test
    fun `should convert empty string to empty list`() {
        // Given
        val dbValue = ""

        // When
        val result = tested.convertToEntityAttribute(dbValue)

        // Then
        Assertions.assertEquals(emptySet<PPETrackedItem>(), result)
    }
}
