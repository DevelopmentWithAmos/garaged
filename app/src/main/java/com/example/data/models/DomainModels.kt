package com.example.data.models

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RoleAdminAccent
import com.example.ui.theme.RoleHelperAccent
import com.example.ui.theme.RoleMechanicAccent
import com.example.ui.theme.RoleOwnerAccent
import com.example.ui.theme.RoleStaffAccent

enum class UserRole(
    val displayName: String,
    val routeSegment: String,
    val badgeLabel: String,
    val summary: String,
    val accessScope: String,
    val accentColor: Color
) {
    ADMIN(
        displayName = "Admin",
        routeSegment = "admin",
        badgeLabel = "PLATFORM",
        summary = "Multi-tenant platform governance, garage onboarding, billing oversight, and system audits.",
        accessScope = "Global SaaS",
        accentColor = RoleAdminAccent
    ),
    OWNER(
        displayName = "Owner",
        routeSegment = "owner",
        badgeLabel = "EXECUTIVE",
        summary = "Garage revenue, staff permissions, inventory valuation, analytics, and workshop settings.",
        accessScope = "Full Garage",
        accentColor = RoleOwnerAccent
    ),
    STAFF(
        displayName = "Staff",
        routeSegment = "staff",
        badgeLabel = "FRONT DESK",
        summary = "Customer intake, vehicle records, job card scheduling, invoicing, and payment reminders.",
        accessScope = "Operations",
        accentColor = RoleStaffAccent
    ),
    MECHANIC(
        displayName = "Mechanic",
        routeSegment = "mechanic",
        badgeLabel = "BAY TECH",
        summary = "Assigned repair orders, diagnostics checklists, parts requests, and status updates.",
        accessScope = "Assigned Jobs",
        accentColor = RoleMechanicAccent
    ),
    HELPER(
        displayName = "Helper",
        routeSegment = "helper",
        badgeLabel = "SUPPORT",
        summary = "Vehicle wash/prep queues, bay readiness checks, tool pickup, and quick task completion.",
        accessScope = "Task Queue",
        accentColor = RoleHelperAccent
    );

    companion object {
        fun fromRouteSegment(segment: String?): UserRole {
            return entries.firstOrNull { it.routeSegment.equals(segment, ignoreCase = true) } ?: OWNER
        }
    }
}

enum class FirebaseConfigState(val label: String) {
    NOT_CONFIGURED("Not Configured"),
    CONFIGURED("Connected"),
    ERROR("Needs Attention")
}

data class FirebaseServiceInfo(
    val id: String,
    val name: String,
    val packageHint: String,
    val purpose: String,
    val status: FirebaseConfigState
)

data class FeatureModuleInfo(
    val id: String,
    val title: String,
    val routePath: String,
    val layer: String,
    val allowedRoles: Set<UserRole>,
    val description: String
)

data class ArchitectureLayerInfo(
    val title: String,
    val path: String,
    val responsibility: String
)

data class SetupStepInfo(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val command: String? = null
)

data class UserProfile(
    val uid: String,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val garageId: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val code: String? = null) : UiState<Nothing>
    data object Empty : UiState<Nothing>
}
