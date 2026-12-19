package com.example.core.errors

sealed interface AppFailure {
    val userMessage: String
    val technicalCode: String

    data class NotConfigured(
        val serviceName: String,
        override val userMessage: String = "$serviceName is awaiting Firebase project configuration.",
        override val technicalCode: String = "FIREBASE_NOT_CONFIGURED"
    ) : AppFailure

    data class Network(
        override val userMessage: String = "Network unavailable. Please check your connection and try again.",
        override val technicalCode: String = "NETWORK_UNAVAILABLE"
    ) : AppFailure

    data class Authentication(
        override val userMessage: String = "Authentication failed. Please sign in again.",
        override val technicalCode: String = "AUTH_ERROR"
    ) : AppFailure

    data class PermissionDenied(
        val requiredRole: String,
        override val userMessage: String = "Access restricted. Requires $requiredRole permissions.",
        override val technicalCode: String = "PERMISSION_DENIED"
    ) : AppFailure

    data class Validation(
        override val userMessage: String,
        override val technicalCode: String = "VALIDATION_ERROR"
    ) : AppFailure

    data class Unknown(
        override val userMessage: String = "Something unexpected happened. Please try again.",
        override val technicalCode: String = "UNKNOWN_ERROR"
    ) : AppFailure
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val failure: AppFailure) : AppResult<Nothing>
}
