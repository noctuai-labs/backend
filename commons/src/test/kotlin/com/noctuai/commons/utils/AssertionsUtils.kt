package com.noctuai.commons.utils

import io.mockk.MockKMatcherScope
import org.assertj.core.api.AbstractThrowableAssert
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.RecursiveComparisonAssert
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.Temporal
import kotlin.math.absoluteValue
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.time.Duration

inline fun <reified T> AbstractThrowableAssert<*, Throwable?>.isInstanceOf(): AbstractThrowableAssert<*, *> =
    isInstanceOf(T::class.java)

inline fun <reified T> RecursiveComparisonAssert<*>.withEquals(
    noinline equals: (T, T) -> Boolean
): RecursiveComparisonAssert<*> = withEqualsForType(equals, T::class.java)

inline fun <reified T> RecursiveComparisonAssert<*>.withComparator(
    comparator: Comparator<T>
): RecursiveComparisonAssert<*> = withComparatorForType(comparator, T::class.java)

fun RecursiveComparisonAssert<*>.ignoringTimeOffsets() =
    withEquals<OffsetDateTime> { a, b -> a.toInstant() == b.toInstant() }

inline fun <reified T : Any> MockKMatcherScope.matchNotThrowing(crossinline block: (T) -> Unit): T =
    match { arg ->
        runCatching { block(arg) }.isSuccess
    }

inline fun <reified T : Any> MockKMatcherScope.timeOffsetIgnoringMatcher(expected: T): T =
    matchNotThrowing { arg ->
        assertThat(expected)
            .usingRecursiveComparison()
            .ignoringTimeOffsets()
            .isEqualTo(arg)
    }

inline fun <reified T : Any> MockKMatcherScope.typesIgnoringMatcher(expected: T, vararg typesToIgnore: KClass<*>): T =
    matchNotThrowing { arg ->
        assertThat(expected)
            .usingRecursiveComparison()
            .ignoringFieldsOfTypes(*typesToIgnore.map { it.java }.toTypedArray())
            .isEqualTo(arg)
    }

inline fun <reified T : Any> MockKMatcherScope.fieldsIgnoringMatcher(
    expected: T,
    vararg fieldsToIgnore: KProperty1<T, *>
): T = matchNotThrowing { arg ->
    assertThat(expected)
        .usingRecursiveComparison()
        .ignoringFields(*fieldsToIgnore.map { it.name }.toTypedArray())
        .isEqualTo(arg)
}

inline fun <reified T : Temporal> MockKMatcherScope.closeToMatcher(expected: T, allowedMargin: Duration) =
    match<T> { arg ->
        arg.until(expected, ChronoUnit.NANOS).absoluteValue <= allowedMargin.inWholeNanoseconds
    }
