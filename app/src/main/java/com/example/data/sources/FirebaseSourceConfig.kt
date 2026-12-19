package com.example.data.sources

import com.example.data.models.FirebaseConfigState

/**
 * Centralized schema & endpoint definitions for future Firebase integration.
 * Intentionally contains NO hardcoded keys or credentials.
 */
object FirebaseSourceConfig {
    const val COLLECTION_GARAGES = "garages"
    const val SUBCOLLECTION_USERS = "users"
    const val SUBCOLLECTION_CUSTOMERS = "customers"
    const val SUBCOLLECTION_VEHICLES = "vehicles"
    const val SUBCOLLECTION_JOBS = "jobs"
    const val SUBCOLLECTION_INVENTORY = "inventory"
    const val SUBCOLLECTION_INVOICES = "invoices"
    const val SUBCOLLECTION_NOTIFICATIONS = "notifications"

    const val STORAGE_VEHICLE_PHOTOS = "garages/{garageId}/vehicles/{vehicleId}/photos"
    const val STORAGE_INVOICES_PDF = "garages/{garageId}/invoices/{invoiceId}.pdf"

    const val FUNCTION_ASSIGN_USER_ROLE = "assignUserRole"
    const val FUNCTION_GENERATE_INVOICE_NUMBER = "generateInvoiceNumber"
    const val FUNCTION_DISPATCH_JOB_NOTIFICATION = "dispatchJobNotification"

    const val FCM_TOPIC_JOBS = "garage_jobs"
    const val FCM_TOPIC_ALERTS = "garage_alerts"

    /**
     * Reflects active provisioned Firebase state (Firestore + Google Sign-In provisioned).
     * Storage, FCM, Cloud Functions, and Email/Password Auth still require manual Console setup.
     */
    fun currentStatus(): FirebaseConfigState = FirebaseConfigState.CONFIGURED
}
