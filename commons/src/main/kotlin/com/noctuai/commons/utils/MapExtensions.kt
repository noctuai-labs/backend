package com.noctuai.commons.utils

import java.util.concurrent.ConcurrentMap

/**
 * Kotlin's variant for Java's [Map.merge][java.util.Map.merge] with a non-null return type and [remappingFunction]
 * accepting single parameter
 */
inline fun <K, V : Any> MutableMap<K, V>.merge(key: K, value: V, remappingFunction: (oldValue: V) -> V): V =
    get(key)
        ?.let { oldValue -> remappingFunction(oldValue).also { newValue -> put(key, newValue) } }
        ?: value.also { put(key, it) }

/**
 * Kotlin's variant for Java's [ConcurrentMap.merge][java.util.concurrent.ConcurrentMap.merge]
 * with a non-null return type and [remappingFunction] accepting single parameter.
 * Calls [ConcurrentMap.merge][java.util.concurrent.ConcurrentMap.merge] underneath
 * to ensure atomicity of the operation
 */
inline fun <K : Any, V : Any> ConcurrentMap<K, V>.merge(
    key: K,
    value: V,
    crossinline remappingFunction: (oldValue: V) -> V
): V = merge(key, value) { oldValue, _ -> remappingFunction(oldValue) }!!

/**
 * Kotlin's variant for Java's [Map.compute][java.util.Map.compute] with a non-null return type and [remappingFunction]
 * accepting single parameter
 */
inline fun <K : Any, V : Any> MutableMap<K, V>.compute(
    key: K,
    remappingFunction: (oldValue: V?) -> V
): V = remappingFunction(get(key)).also { put(key, it) }

/**
 * Kotlin's variant for Java's [ConcurrentMap.compute][java.util.concurrent.ConcurrentMap.compute]
 * with a non-null return type and [remappingFunction] accepting single parameter.
 * Calls [ConcurrentMap.compute][java.util.concurrent.ConcurrentMap.compute] underneath
 * to ensure atomicity of the operation
 */
inline fun <K : Any, V : Any> ConcurrentMap<K, V>.compute(
    key: K,
    crossinline remappingFunction: (oldValue: V?) -> V
): V = compute(key) { _, oldValue -> remappingFunction(oldValue) }!!
