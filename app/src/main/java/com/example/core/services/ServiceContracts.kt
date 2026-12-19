package com.example.core.services

import com.example.core.errors.AppResult
import com.example.data.models.FirebaseConfigState
import com.example.data.models.UserProfile
import com.example.data.models.UserRole

interface AuthService {
    val configState: FirebaseConfigState
    suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile>
    suspend fun signOut(): AppResult<Unit>
    suspend fun currentUser(): AppResult<UserProfile?>
}

interface DatabaseService {
    val configState: FirebaseConfigState
    suspend fun fetchDocument(collectionPath: String, documentId: String): AppResult<Map<String, String>>
    suspend fun setDocument(collectionPath: String, documentId: String, fields: Map<String, String>): AppResult<Unit>
}

interface StorageService {
    val configState: FirebaseConfigState
    suspend fun uploadBytes(path: String, contentType: String): AppResult<String>
    suspend fun deleteFile(path: String): AppResult<Unit>
}

interface MessagingService {
    val configState: FirebaseConfigState
    suspend fun fetchDeviceToken(): AppResult<String>
    suspend fun subscribeToTopic(topic: String): AppResult<Unit>
}

interface CloudFunctionsService {
    val configState: FirebaseConfigState
    suspend fun invokeAssignRole(uid: String, role: UserRole): AppResult<Unit>
    suspend fun invokeGenerateInvoiceNumber(garageId: String): AppResult<String>
}
