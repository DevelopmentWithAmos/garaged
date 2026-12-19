package com.example.core.services

import com.example.core.errors.AppFailure
import com.example.core.errors.AppResult
import com.example.data.models.FirebaseConfigState
import com.example.data.models.UserProfile
import com.example.data.models.UserRole
import com.example.data.repositories.AuthRepository
import com.example.data.repositories.FoundationAuthRepository
import com.example.data.repositories.FoundationGarageRepository
import com.example.data.repositories.FoundationNotificationRepository
import com.example.data.repositories.FoundationStorageRepository
import com.example.data.repositories.GarageRepository
import com.example.data.repositories.NotificationRepository
import com.example.data.repositories.StorageRepository
import com.example.data.sources.FirebaseSourceConfig

/**
 * Unconfigured safe implementations that clearly surface NotConfigured errors
 * rather than fabricating credentials or pretending Firebase is connected.
 */
private class UnconfiguredAuthService : AuthService {
    override val configState: FirebaseConfigState = FirebaseSourceConfig.currentStatus()
    override suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Authentication"))
    override suspend fun signOut(): AppResult<Unit> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Authentication"))
    override suspend fun currentUser(): AppResult<UserProfile?> = AppResult.Success(null)
}

private class UnconfiguredDatabaseService : DatabaseService {
    override val configState: FirebaseConfigState = FirebaseSourceConfig.currentStatus()
    override suspend fun fetchDocument(collectionPath: String, documentId: String): AppResult<Map<String, String>> =
        AppResult.Error(AppFailure.NotConfigured("Cloud Firestore"))
    override suspend fun setDocument(collectionPath: String, documentId: String, fields: Map<String, String>): AppResult<Unit> =
        AppResult.Error(AppFailure.NotConfigured("Cloud Firestore"))
}

private class UnconfiguredStorageService : StorageService {
    override val configState: FirebaseConfigState = FirebaseSourceConfig.currentStatus()
    override suspend fun uploadBytes(path: String, contentType: String): AppResult<String> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Storage"))
    override suspend fun deleteFile(path: String): AppResult<Unit> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Storage"))
}

private class UnconfiguredMessagingService : MessagingService {
    override val configState: FirebaseConfigState = FirebaseSourceConfig.currentStatus()
    override suspend fun fetchDeviceToken(): AppResult<String> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Cloud Messaging"))
    override suspend fun subscribeToTopic(topic: String): AppResult<Unit> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Cloud Messaging"))
}

private class UnconfiguredCloudFunctionsService : CloudFunctionsService {
    override val configState: FirebaseConfigState = FirebaseSourceConfig.currentStatus()
    override suspend fun invokeAssignRole(uid: String, role: UserRole): AppResult<Unit> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Cloud Functions"))
    override suspend fun invokeGenerateInvoiceNumber(garageId: String): AppResult<String> =
        AppResult.Error(AppFailure.NotConfigured("Firebase Cloud Functions"))
}

/**
 * Lightweight dependency injection container mirroring the Riverpod provider graph pattern.
 * Swap unconfigured services with real Firebase SDK adapters after project setup.
 */
object ServiceRegistry {
    val authService: AuthService by lazy { UnconfiguredAuthService() }
    val databaseService: DatabaseService by lazy { UnconfiguredDatabaseService() }
    val storageService: StorageService by lazy { UnconfiguredStorageService() }
    val messagingService: MessagingService by lazy { UnconfiguredMessagingService() }
    val functionsService: CloudFunctionsService by lazy { UnconfiguredCloudFunctionsService() }

    val authRepository: AuthRepository by lazy { FoundationAuthRepository(authService) }
    val garageRepository: GarageRepository by lazy { FoundationGarageRepository(databaseService, functionsService) }
    val storageRepository: StorageRepository by lazy { FoundationStorageRepository(storageService) }
    val notificationRepository: NotificationRepository by lazy { FoundationNotificationRepository(messagingService) }
}
