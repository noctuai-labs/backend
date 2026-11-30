package com.noctuai.commons.utils

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

class CompletableTaskMap<K : Any, V : Any> {
    private val waitingMap = ConcurrentHashMap<K, CompletableDeferred<V>>()

    fun submitTask(key: K) {
        waitingMap[key] = CompletableDeferred()
    }

    suspend fun awaitTask(key: K, timeoutMillis: Long): V {
        val task = waitingMap[key] ?: throw NoSuchElementException("There is no waiting task with key: $key")
        return withTimeout(timeoutMillis) {
            try {
                task.await()
            } finally {
                waitingMap.remove(key)
            }
        }
    }

    fun completeTask(key: K, result: V) {
        waitingMap[key]?.complete(result)
    }
}
