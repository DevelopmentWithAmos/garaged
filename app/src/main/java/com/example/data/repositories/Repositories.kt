package com.example.data.repositories

import com.example.core.errors.AppFailure
import com.example.core.errors.AppResult
import com.example.core.services.AuthService
import com.example.core.services.CloudFunctionsService
import com.example.core.services.DatabaseService
import com.example.core.services.MessagingService
import com.example.core.services.StorageService
import com.example.data.models.UserProfile
import com.example.data.models.UserRole

interface AuthRepository {
    suspend fun signIn(email: String, password: String): AppResult<UserProfile>
    suspend fun signOut(): AppResult<Unit>
    suspend fun activeProfile(): AppResult<UserProfile?>
}

interface GarageRepository {
    suspend fun fetchGarageMetadata(garageId: String): AppResult<Map<String, String>>
    suspend fun requestInvoiceNumber(garageId: String): AppResult<String>
}

interface StorageRepository {
    suspend fun uploadVehiclePhoto(garageId: String, vehicleId: String): AppResult<String>
}

interface NotificationRepository {
    suspend fun registerForJobAlerts(): AppResult<String>
}

class FoundationAuthRepository(
    private val authService: AuthService
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): AppResult<UserProfile> {
        if (email.isBlank() || !email.contains("@")) {
            return AppResult.Error(AppFailure.Validation("Please enter a valid work email address."))
        }
        return authService.signInWithEmail(email, password)
    }

    override suspend fun signOut(): AppResult<Unit> = authService.signOut()

    override suspend fun activeProfile(): AppResult<UserProfile?> = authService.currentUser()
}

class FoundationGarageRepository(
    private val databaseService: DatabaseService,
    private val functionsService: CloudFunctionsService
) : GarageRepository {
    override suspend fun fetchGarageMetadata(garageId: String): AppResult<Map<String, String>> {
        return databaseService.fetchDocument("garages", garageId)
    }

    override suspend fun requestInvoiceNumber(garageId: String): AppResult<String> {
        return functionsService.invokeGenerateInvoiceNumber(garageId)
    }
}

class FoundationStorageRepository(
    private val storageService: StorageService
) : StorageRepository {
    override suspend fun uploadVehiclePhoto(garageId: String, vehicleId: String): AppResult<String> {
        return storageService.uploadBytes(
            path = "garages/$garageId/vehicles/$vehicleId/photos/inspection.jpg",
            contentType = "image/jpeg"
        )
    }
}

class FoundationNotificationRepository(
    private val messagingService: MessagingService
) : NotificationRepository {
    override suspend fun registerForJobAlerts(): AppResult<String> {
        return messagingService.fetchDeviceToken()
    }
}
