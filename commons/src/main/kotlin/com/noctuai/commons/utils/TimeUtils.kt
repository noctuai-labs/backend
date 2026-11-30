package com.noctuai.commons.utils

import java.time.Instant
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit
import kotlin.time.Duration
import kotlin.time.toJavaDuration

operator fun Instant.plus(duration: Duration): Instant = plusNanos(duration.inWholeNanoseconds)
operator fun Instant.minus(duration: Duration): Instant = minusNanos(duration.inWholeNanoseconds)

operator fun OffsetDateTime.plus(duration: Duration): OffsetDateTime = plus(duration.toJavaDuration())
operator fun OffsetDateTime.minus(duration: Duration): OffsetDateTime = minus(duration.toJavaDuration())

fun Duration.Companion.between(first: OffsetDateTime, second: OffsetDateTime): Duration =
    first.until(second, ChronoUnit.NANOS).nanoseconds

fun OffsetDateTime.millisFromNow() = ChronoUnit.MILLIS.between(OffsetDateTime.now(), this).coerceAtLeast(0)
fun Instant.millisFromNow() = ChronoUnit.MILLIS.between(Instant.now(), this).coerceAtLeast(0)
