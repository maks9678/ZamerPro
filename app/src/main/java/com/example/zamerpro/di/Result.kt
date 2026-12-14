package com.example.zamerpro.di

import kotlin.coroutines.cancellation.CancellationException

/**
 * Универсальный результат операции данных/сети.
 * Позволяет единообразно обрабатывать успех, ошибку и загрузку в ViewModel/UI.
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val throwable: Throwable) : Result<Nothing>()
    object Loading : Result<Nothing>()
}

/**
 * Утилита для безопасного вызова suspend-функций с автоматическим try/catch.
 */
suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> {
    return try {
        Result.Success(block())
    } catch (t: Throwable) {
        if(t is CancellationException) throw t
        Result.Error(t)
    }
}

/**
 * Удобный map для преобразования Result без потери информации об ошибке.
 */
inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Error -> this
    Result.Loading -> Result.Loading
}


