package com.noctuai.commons.utils

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

suspend inline fun <T> asyncList(
    size: Int,
    context: CoroutineContext = EmptyCoroutineContext,
    crossinline init: suspend (Int) -> T
): List<T> = withContext(context) {
    List(size) { element ->
        async { init(element) }
    }.awaitAll()
}

suspend inline fun <T, R> Iterable<T>.asyncMap(
    context: CoroutineContext = EmptyCoroutineContext,
    crossinline transform: suspend (T) -> R
): List<R> = withContext(context) {
    map { async { transform(it) } }.awaitAll()
}
