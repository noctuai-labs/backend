package com.noctuai.commons.utils

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle
import java.util.concurrent.ConcurrentHashMap

@TestInstance(Lifecycle.PER_CLASS)
class MapExtensionsTest {

    @Nested
    inner class MapMergeOnMutableMap {

        @Test
        fun `should retrieve properly remapped existing value`() {
            // Given
            val key = "key"
            val oldValue = 2
            val newValue = 3
            val map = mutableMapOf("key" to oldValue)

            // When
            val result = map.merge(key, newValue) { old -> old * newValue }
            val resultOnGet = map[key]

            // Then
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(oldValue * newValue)
        }

        @Test
        fun `should put and retrieve newValue when old value is not present`() {
            // Given
            val key = "key"
            val newValue = 3
            val map = mutableMapOf<String, Int>()

            // When
            val resultBeforeMerge = map[key]
            val result = map.merge(key, newValue) { old -> old * newValue }
            val resultOnGet = map[key]

            // Then
            assertThat(resultBeforeMerge).isNull()
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(newValue)
        }
    }

    @Nested
    inner class MapMergeOnConcurrentHashMap {

        @Test
        fun `should retrieve properly remapped existing value`() {
            // Given
            val key = "key"
            val oldValue = 2
            val newValue = 3
            val map = ConcurrentHashMap<String, Int>().apply { put("key", oldValue) }

            // When
            val result = map.merge(key, newValue) { old -> old * newValue }
            val resultOnGet = map[key]

            // Then
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(oldValue * newValue)
        }

        @Test
        fun `should put and retrieve newValue when old value is not present`() {
            // Given
            val key = "key"
            val newValue = 3
            val map = ConcurrentHashMap<String, Int>()

            // When
            val resultBeforeMerge = map[key]
            val result = map.merge(key, newValue) { old -> old * newValue }
            val resultOnGet = map[key]

            // Then
            assertThat(resultBeforeMerge).isNull()
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(newValue)
        }
    }

    @Nested
    inner class MapComputeOnMutableMap {

        @Test
        fun `should retrieve properly value for remapping previously existing entry`() {
            // Given
            val key = "key"
            val oldValue = 2
            val oldValueMultiplier = 4
            val newValueIfOldMissing = 10
            val map = mutableMapOf("key" to oldValue)

            // When
            val result = map.compute(key) { old -> old?.let { it * oldValueMultiplier } ?: newValueIfOldMissing }
            val resultOnGet = map[key]

            // Then
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(oldValue * oldValueMultiplier)
        }

        @Test
        fun `should retrieve proper remapping value for previously missing entry`() {
            // Given
            val key = "key"
            val oldValueMultiplier = 4
            val newValueIfOldMissing = 10
            val map = mutableMapOf<String, Int>()

            // When
            val resultBeforeCompute = map[key]
            val result = map.compute(key) { old -> old?.let { it * oldValueMultiplier } ?: newValueIfOldMissing }
            val resultOnGet = map[key]

            // Then
            assertThat(resultBeforeCompute).isNull()
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(newValueIfOldMissing)
        }
    }

    @Nested
    inner class MapComputeOnConcurrentHashMap {

        @Test
        fun `should retrieve properly value for remapping previously existing entry`() {
            // Given
            val key = "key"
            val oldValue = 2
            val oldValueMultiplier = 4
            val newValueIfOldMissing = 10
            val map = ConcurrentHashMap<String, Int>().apply { put("key", oldValue) }

            // When
            val result = map.compute(key) { old -> old?.let { it * oldValueMultiplier } ?: newValueIfOldMissing }
            val resultOnGet = map[key]

            // Then
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(oldValue * oldValueMultiplier)
        }

        @Test
        fun `should retrieve proper remapping value for previously missing entry`() {
            // Given
            val key = "key"
            val oldValueMultiplier = 4
            val newValueIfOldMissing = 10
            val map = ConcurrentHashMap<String, Int>()

            // When
            val resultBeforeCompute = map[key]
            val result = map.compute(key) { old -> old?.let { it * oldValueMultiplier } ?: newValueIfOldMissing }
            val resultOnGet = map[key]

            // Then
            assertThat(resultBeforeCompute).isNull()
            assertThat(result).isEqualTo(resultOnGet).isEqualTo(newValueIfOldMissing)
        }
    }
}
