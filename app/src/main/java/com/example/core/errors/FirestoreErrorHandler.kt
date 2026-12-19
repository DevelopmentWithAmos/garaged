package com.example.core.errors

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Converts Firebase/Auth/Firestore exceptions into clean, user-facing messages.
 * Never exposes raw exception payloads directly in UI.
 */
fun toUserFriendlyMessage(error: Throwable): String {
    val causes = generateSequence(error) { it.cause }.toList()
    val authErr = causes.firstOrNull { it is FirebaseAuthInvalidUserException || it is FirebaseAuthInvalidCredentialsException || it is FirebaseAuthUserCollisionException }
    val networkErr = causes.firstOrNull { it is FirebaseNetworkException }
    val firestoreErr = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    return when {
        networkErr != null -> "Network unavailable. Please check your internet connection and try again."
        authErr is FirebaseAuthInvalidUserException -> "This account is disabled or no longer exists."
        authErr is FirebaseAuthInvalidCredentialsException -> "Your session credentials are invalid or expired. Please sign in again."
        authErr is FirebaseAuthUserCollisionException -> "An account already exists with this email address."
        firestoreErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "You do not have permission to perform this action."
        firestoreErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud service is temporarily unavailable. Please retry in a moment."
        firestoreErr?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "The request timed out. Please try again."
        else -> "Unable to complete your request right now. Please try again."
    }
}
