package com.warehouse.mobile.domain.model

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val exception: AppException) : Result<Nothing>()
    object Loading : Result<Nothing>()

    val isSuccess: Boolean
        get() = this is Success

    val isError: Boolean
        get() = this is Error

    val isLoading: Boolean
        get() = this is Loading

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    fun exceptionOrNull(): AppException? = when (this) {
        is Error -> exception
        else -> null
    }
}

sealed class AppException(
    override val message: String,
    override val cause: Throwable? = null
) : Exception(message, cause) {
    
    data class NetworkException(
        override val message: String = "Network error occurred",
        override val cause: Throwable? = null
    ) : AppException(message, cause)
    
    data class AuthenticationException(
        override val message: String = "Authentication failed",
        override val cause: Throwable? = null
    ) : AppException(message, cause)
    
    data class UnauthorizedException(
        override val message: String = "Unauthorized access",
        override val cause: Throwable? = null
    ) : AppException(message, cause)
    
    data class ServerException(
        val code: Int,
        override val message: String = "Server error",
        override val cause: Throwable? = null
    ) : AppException(message, cause)
    
    data class ValidationException(
        override val message: String = "Validation failed",
        val errors: Map<String, String> = emptyMap(),
        override val cause: Throwable? = null
    ) : AppException(message, cause)
    
    data class UnknownException(
        override val message: String = "Unknown error occurred",
        override val cause: Throwable? = null
    ) : AppException(message, cause)
}

inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(data)
    return this
}

inline fun <T> Result<T>.onError(action: (AppException) -> Unit): Result<T> {
    if (this is Result.Error) action(exception)
    return this
}

inline fun <T> Result<T>.onLoading(action: () -> Unit): Result<T> {
    if (this is Result.Loading) action()
    return this
}
