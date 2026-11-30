package com.noctuai.commons.utils

inline infix fun <T> Boolean.then(value: () -> T): T? = if (this) value() else null

inline fun <T, R> Pair<T, T>.map(transform: (T) -> R): Pair<R, R> = transform(first) to transform(second)

inline fun <T, R> Pair<Iterable<T>, Iterable<T>>.flatMap(transform: (T) -> Iterable<R>): Pair<List<R>, List<R>> =
    first.flatMap { transform(it) } to second.flatMap { transform(it) }
