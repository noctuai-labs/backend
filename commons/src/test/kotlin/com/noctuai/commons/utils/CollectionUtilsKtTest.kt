package com.noctuai.commons.utils

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

internal class CollectionUtilsKtTest {

    @Nested
    inner class SubtractWithDuplicatesTest {

        @Test
        fun `should return empty list for collections with the same elements`() {
            // Given
            val c1 = listOf(1, 2, 3)
            val c2 = listOf(1, 2, 3)

            // When
            val result = c1.subtractWithDuplicates(c2)

            // Then
            Assertions.assertIterableEquals(emptyList<Int>(), result)
        }

        @Test
        fun `should return subtracted elements from collections without duplicates`() {
            // Given
            val c1 = listOf(1, 2, 3, 4, 5)
            val c2 = listOf(1, 2, 3)

            // When
            val result = c1.subtractWithDuplicates(c2)

            // Then
            Assertions.assertIterableEquals(listOf(4, 5), result)
        }

        @Test
        fun `should return subtracted elements from first collection without other elements from second collection`() {
            // Given
            val c1 = listOf(1, 2, 3, 4)
            val c2 = listOf(1, 2, 3, 6, 7)

            // When
            val result = c1.subtractWithDuplicates(c2)

            // Then
            Assertions.assertIterableEquals(listOf(4), result)
        }

        @Test
        fun `should return subtracted elements from collections with duplicates`() {
            // Given
            val c1 = listOf(1, 2, 3, 3, 3, 3, 4)
            val c2 = listOf(1, 2, 3, 3)

            // When
            val result = c1.subtractWithDuplicates(c2)

            // Then
            Assertions.assertIterableEquals(listOf(3, 3, 4), result)
        }
    }
}
