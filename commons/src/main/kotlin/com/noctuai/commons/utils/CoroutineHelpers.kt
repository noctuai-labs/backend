package com.noctuai.commons.utils

import kotlinx.coroutines.CancellationException

inline fun <T> runCatchingSuspend(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (ex: CancellationException) {
    throw ex
} catch (ex: Exception) {
    Result.failure(ex)
}
