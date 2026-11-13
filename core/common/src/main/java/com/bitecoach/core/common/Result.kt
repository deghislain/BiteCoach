package com.bitecoach.core.common

/**
 * A generic wrapper for async operations.
 * Used by ViewModels to represent loading / success / error states.
 */
sealed class Result<out T> {
    data object Loading : Result<Nothing>()
    data class  Success<T>(val data: T) : Result<T>()
    data class  Error(val message: String, val cause: Throwable? = null) : Result<Nothing>()
}

/** Returns true only when this is [Result.Loading]. */
val Result<*>.isLoading get() = this is Result.Loading

/** Executes [block] when the result is [Result.Success]. */
inline fun <T> Result<T>.onSuccess(block: (T) -> Unit): Result<T> {
    if (this is Result.Success) block(data)
    return this
}

/** Executes [block] when the result is [Result.Error]. */
inline fun <T> Result<T>.onError(block: (String) -> Unit): Result<T> {
    if (this is Result.Error) block(message)
    return this
}
