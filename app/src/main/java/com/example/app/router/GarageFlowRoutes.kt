package com.example.app.router

import com.example.data.models.UserRole

object GarageFlowRoutes {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_FOUNDATION = "foundation"
    const val ARG_ROLE = "role"
    const val ROUTE_ROLE_PREVIEW = "role/{$ARG_ROLE}"

    fun rolePreview(role: UserRole): String = "role/${role.routeSegment}"
}

enum class FoundationTab(
    val id: String,
    val label: String
) {
    OVERVIEW("overview", "Overview"),
    DESIGN("design", "Design"),
    ROLES("roles", "Roles"),
    FIREBASE("firebase", "Firebase")
}
