package com.example.core.constants

import com.example.data.models.ArchitectureLayerInfo
import com.example.data.models.FeatureModuleInfo
import com.example.data.models.FirebaseConfigState
import com.example.data.models.FirebaseServiceInfo
import com.example.data.models.SetupStepInfo
import com.example.data.models.UserRole

object AppConstants {
    const val APP_NAME = "GarageFlow"
    const val APP_TAGLINE = "Smart Garage. Smarter Management."
    const val APP_VERSION = "1.0.0-foundation"

    val architectureLayers = listOf(
        ArchitectureLayerInfo(
            title = "App Shell & Routing",
            path = "app/ & router/",
            responsibility = "Theme tokens, adaptive Scaffold, Navigation Compose routes, and role guards."
        ),
        ArchitectureLayerInfo(
            title = "Core Design System",
            path = "core/widgets/ & ui/theme/",
            responsibility = "13 reusable white glassmorphism components, error contracts, and DI registry."
        ),
        ArchitectureLayerInfo(
            title = "Data & Repositories",
            path = "data/models/ & repositories/",
            responsibility = "Immutable domain models, Firestore collection contracts, and safe unconfigured stubs."
        ),
        ArchitectureLayerInfo(
            title = "Feature Modules",
            path = "features/{module}/",
            responsibility = "Splash, Auth, Role Dashboards, Customers, Vehicles, Jobs, Inventory, Billing."
        )
    )

    val featureModules = listOf(
        FeatureModuleInfo(
            id = "customers",
            title = "Customers",
            routePath = "/customers",
            layer = "features/customers",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF),
            description = "CRM profiles, service history, and contact preferences."
        ),
        FeatureModuleInfo(
            id = "vehicles",
            title = "Vehicles",
            routePath = "/vehicles",
            layer = "features/vehicles",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF, UserRole.MECHANIC),
            description = "VIN registry, odometer logs, warranty status, and inspection photos."
        ),
        FeatureModuleInfo(
            id = "jobs",
            title = "Job Cards",
            routePath = "/jobs",
            layer = "features/jobs",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER),
            description = "Bay assignments, repair workflows, parts allocation, and approvals."
        ),
        FeatureModuleInfo(
            id = "inventory",
            title = "Inventory",
            routePath = "/inventory",
            layer = "features/inventory",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF, UserRole.MECHANIC),
            description = "Spare parts SKUs, low-stock alerts, suppliers, and reorder logs."
        ),
        FeatureModuleInfo(
            id = "billing",
            title = "Billing",
            routePath = "/billing",
            layer = "features/billing",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF),
            description = "Estimates, GST/tax invoices, payment status, and receipts."
        ),
        FeatureModuleInfo(
            id = "reports",
            title = "Reports",
            routePath = "/reports",
            layer = "features/reports",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER),
            description = "Daily bay throughput, technician utilization, and revenue trends."
        ),
        FeatureModuleInfo(
            id = "notifications",
            title = "Notifications",
            routePath = "/notifications",
            layer = "features/notifications",
            allowedRoles = UserRole.entries.toSet(),
            description = "Real-time FCM job alerts, customer approvals, and low-stock pushes."
        ),
        FeatureModuleInfo(
            id = "settings",
            title = "Settings",
            routePath = "/settings",
            layer = "features/settings",
            allowedRoles = setOf(UserRole.ADMIN, UserRole.OWNER, UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER),
            description = "Role preferences, glass performance toggle, and garage profile."
        )
    )

    val firebaseServices = listOf(
        FirebaseServiceInfo(
            id = "auth",
            name = "Firebase Authentication",
            packageHint = "firebase_auth (Google Sign-In)",
            purpose = "Google Sign-In via Credential Manager active. Email/Password requires manual Console enablement.",
            status = FirebaseConfigState.CONFIGURED
        ),
        FirebaseServiceInfo(
            id = "firestore",
            name = "Cloud Firestore",
            packageHint = "cloud_firestore (Enterprise)",
            purpose = "Multi-tenant database connected with verified zero-trust security rules for users, garages, and invitations.",
            status = FirebaseConfigState.CONFIGURED
        ),
        FirebaseServiceInfo(
            id = "storage",
            name = "Firebase Storage",
            packageHint = "firebase_storage",
            purpose = "Vehicle inspection photos, damage reports, and generated invoice PDFs (manual Console setup).",
            status = FirebaseConfigState.NOT_CONFIGURED
        ),
        FirebaseServiceInfo(
            id = "fcm",
            name = "Cloud Messaging (FCM)",
            packageHint = "firebase_messaging",
            purpose = "Push notifications for new bay assignments and approvals (manual Console setup).",
            status = FirebaseConfigState.NOT_CONFIGURED
        ),
        FirebaseServiceInfo(
            id = "functions",
            name = "Cloud Functions",
            packageHint = "cloud_functions",
            purpose = "Trusted server logic for role claims, invoice numbering, and AI diagnostics (manual Console setup).",
            status = FirebaseConfigState.NOT_CONFIGURED
        )
    )

    val setupSteps = listOf(
        SetupStepInfo(
            stepNumber = 1,
            title = "Install FlutterFire CLI (Cross-Platform)",
            description = "In your Flutter SDK workspace, activate FlutterFire CLI to bind Android & iOS together.",
            command = "dart pub global activate flutterfire_cli"
        ),
        SetupStepInfo(
            stepNumber = 2,
            title = "Configure Firebase Project",
            description = "Generate real firebase_options.dart, google-services.json, and GoogleService-Info.plist.",
            command = "flutterfire configure --project=<your-firebase-id>"
        ),
        SetupStepInfo(
            stepNumber = 3,
            title = "Enable Backend Products",
            description = "Enable Authentication, Firestore, Storage, FCM, and Functions in Firebase Console."
        ),
        SetupStepInfo(
            stepNumber = 4,
            title = "Deploy Security Rules & Claims",
            description = "Enforce tenant isolation by garageId and custom role claims (ADMIN..HELPER)."
        )
    )

    val firestoreCollections = listOf(
        "garages/{garageId}",
        "garages/{garageId}/users/{uid}",
        "garages/{garageId}/customers/{customerId}",
        "garages/{garageId}/vehicles/{vehicleId}",
        "garages/{garageId}/jobs/{jobId}",
        "garages/{garageId}/inventory/{skuId}",
        "garages/{garageId}/invoices/{invoiceId}",
        "garages/{garageId}/notifications/{notifId}"
    )

    val colorSwatches = listOf(
        Triple("Primary Navy", "#142D4E", 0xFF142D4E),
        Triple("Electric Blue", "#2563EB", 0xFF2563EB),
        Triple("Light Blue", "#60A5FA", 0xFF60A5FA),
        Triple("Background", "#F5F8FF", 0xFFF5F8FF),
        Triple("Card Surface", "#FFFFFF", 0xFFFFFFFF),
        Triple("Main Text", "#172033", 0xFF172033),
        Triple("Secondary Text", "#718096", 0xFF718096),
        Triple("Border", "#E5EAF2", 0xFFE5EAF2),
        Triple("Success", "#16A34A", 0xFF16A34A),
        Triple("Warning", "#F59E0B", 0xFFF59E0B),
        Triple("Error", "#DC2626", 0xFFDC2626)
    )
}
