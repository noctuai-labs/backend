package com.noctuai.commons.utils

import java.util.EnumMap
import java.util.EnumSet

fun <T> Iterable<T>.subtractWithDuplicates(other: Iterable<T>): List<T> =
    toMutableList().apply { other.forEach(this::remove) }

/**
 * Alias to [kotlin.collections.toList] applicable on [Collection][kotlin.collections.Collection] receiver,
 * indicating intentional copying of the contents to a new list and not just collection transformation
 */
fun <T> Collection<T>.copyToList() = toList()

inline fun <reified K : Enum<K>, V> enumMapOf(vararg pairs: Pair<K, V>): EnumMap<K, V> =
    pairs.toMap(EnumMap(K::class.java))

inline fun <reified K : Enum<K>, V> Iterable<Pair<K, V>>.toEnumMap(): EnumMap<K, V> = toMap(EnumMap(K::class.java))

inline fun <reified K : Enum<K>, V> Map<K, V>.toEnumMap(): EnumMap<K, V> = toMap(EnumMap(K::class.java))

inline fun <reified T : Enum<T>> enumSetOf(vararg values: T): EnumSet<T> =
    values.toCollection(EnumSet.noneOf(T::class.java))

inline fun <reified T : Enum<T>> Iterable<T>.toEnumSet(): EnumSet<T> = toCollection(EnumSet.noneOf(T::class.java))

fun <T> Iterable<T>.splitAt(index: Int): Pair<List<T>, List<T>> = take(index) to drop(index)
