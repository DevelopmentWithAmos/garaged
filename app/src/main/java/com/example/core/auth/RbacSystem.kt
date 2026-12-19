package com.example.core.auth

import com.example.data.models.UserRole

/**
 * All 48 centralized RBAC permission identifiers for GarageFlow.
 * Zero hardcoded role checks should be scattered across UI screens;
 * always evaluate through AuthorizationService.
 */
enum class Permission(
    val key: String,
    val label: String,
    val category: String,
    val description: String,
    val isSensitive: Boolean = false
) {
    CUSTOMER_VIEW("customer.view", "View Customers", "Customers", "Search and view customer profiles."),
    CUSTOMER_CREATE("customer.create", "Register Customers", "Customers", "Create new customer records."),
    CUSTOMER_UPDATE("customer.update", "Edit Customers", "Customers", "Update customer contact details."),
    CUSTOMER_DELETE("customer.delete", "Delete Customers", "Customers", "Archive or remove customer records.", isSensitive = true),
    CUSTOMER_EXPORT("customer.export", "Export Customers", "Customers", "Export customer directories to CSV.", isSensitive = true),
    CUSTOMER_IMPORT("customer.import", "Import Customers", "Customers", "Bulk import customers from CSV files.", isSensitive = true),
    CUSTOMER_NOTES_MANAGE("customer.notes.manage", "Manage Customer Notes", "Customers", "Add, edit, and complete customer notes & follow-ups."),
    CUSTOMER_COMMUNICATION("customer.communication", "Customer Communication", "Customers", "Contact customers via call, WhatsApp, SMS, or email."),

    VEHICLE_VIEW("vehicle.view", "View Vehicles", "Vehicles", "View vehicle records and service history."),
    VEHICLE_CREATE("vehicle.create", "Register Vehicles", "Vehicles", "Check in and register new vehicles."),
    VEHICLE_UPDATE("vehicle.update", "Edit Vehicles", "Vehicles", "Update odometer, VIN, and vehicle details."),
    VEHICLE_ARCHIVE("vehicle.archive", "Archive Vehicles", "Vehicles", "Archive or restore vehicle records.", isSensitive = true),
    VEHICLE_CHECKIN("vehicle.checkin", "Vehicle Check-In", "Vehicles", "Perform smart vehicle check-ins and update status."),
    VEHICLE_INSPECTION("vehicle.inspection", "Vehicle Inspection", "Vehicles", "Record condition reports and damage markers."),
    VEHICLE_PHOTOS_UPLOAD("vehicle.photos.upload", "Upload Vehicle Photos", "Vehicles", "Capture and attach vehicle condition photos."),
    VEHICLE_HISTORY_VIEW("vehicle.history.view", "View Vehicle History", "Vehicles", "View full vehicle service and odometer history."),
    VEHICLE_REMINDERS_MANAGE("vehicle.reminders.manage", "Manage Service Reminders", "Vehicles", "Configure maintenance, insurance, and PUC reminders."),

    JOBCARD_VIEW("jobcard.view", "View Job Cards", "Job Cards", "View authorized or assigned job cards."),
    JOBCARD_CREATE("jobcard.create", "Create Job Cards", "Job Cards", "Open new job card drafts and complaints."),
    JOBCARD_ASSIGN("jobcard.assign", "Assign Mechanics", "Job Cards", "Assign technicians and helpers to jobs."),
    JOBCARD_UPDATE("jobcard.update", "Update Job Cards", "Job Cards", "Update diagnosis, tasks, notes, and photos."),
    JOBCARD_INSPECT("jobcard.inspect", "Inspect Vehicles (Job)", "Job Cards", "Record job card inspection checklists and diagnosis."),
    JOBCARD_ESTIMATE_CREATE("jobcard.estimate.create", "Create Estimates", "Job Cards", "Build and revise labour, parts, and GST estimates."),
    JOBCARD_ESTIMATE_APPROVE("jobcard.estimate.approve", "Record Estimate Approvals", "Job Cards", "Record customer estimate and additional work approvals.", isSensitive = true),
    JOBCARD_STATUS_UPDATE("jobcard.status.update", "Update Job Status", "Job Cards", "Advance, pause, or resume job card workflow stages."),
    JOBCARD_COMPLETE("jobcard.complete", "Complete Jobs", "Job Cards", "Mark assigned repair or prep tasks done."),
    JOBCARD_QUALITY_CHECK("jobcard.quality_check", "Quality Check", "Job Cards", "Perform pre-delivery quality inspection sign-off.", isSensitive = true),
    JOBCARD_CANCEL("jobcard.cancel", "Cancel Job Cards", "Job Cards", "Cancel an open job card with a mandatory reason.", isSensitive = true),
    JOBCARD_DOCUMENTS_EXPORT("jobcard.documents.export", "Export Job Card PDF", "Job Cards", "Preview, print, and share job card PDF documents."),

    SERVICE_VIEW("service.view", "View Services", "Services", "Browse service catalog, categories, checklists, and packages."),
    SERVICE_CREATE("service.create", "Create Services", "Services", "Add new garage services, categories, and service packages."),
    SERVICE_EDIT("service.edit", "Edit Services", "Services", "Edit service details, checklists, and required parts."),
    SERVICE_PRICE_MANAGE("service.price.manage", "Manage Service Pricing", "Services", "Update labour charges, bulk prices, package discounts, and price overrides.", isSensitive = true),
    SERVICE_ARCHIVE("service.archive", "Archive Services", "Services", "Archive or restore services, categories, and packages.", isSensitive = true),

    INVENTORY_VIEW("inventory.view", "View Inventory", "Inventory", "Check spare parts stock and requests."),
    INVENTORY_MANAGE("inventory.manage", "Manage Inventory", "Inventory", "Adjust stock quantities, SKUs, and vendors.", isSensitive = true),

    INVOICE_VIEW("invoice.view", "View Invoices", "Billing", "View estimates and service invoices."),
    INVOICE_CREATE("invoice.create", "Prepare Invoices", "Billing", "Draft estimates and invoices."),
    INVOICE_FINALIZE("invoice.finalize", "Finalize Invoices", "Billing", "Lock and issue final tax invoices.", isSensitive = true),
    PAYMENT_RECORD("payment.record", "Record Payments", "Billing", "Record customer payments and receipts.", isSensitive = true),

    STAFF_MANAGE("staff.manage", "Manage Team", "Operations", "Invite, edit, block, or adjust member permissions.", isSensitive = true),
    ATTENDANCE_MANAGE("attendance.manage", "Manage Attendance", "Operations", "Track daily team attendance logs."),
    SALARY_MANAGE("salary.manage", "Manage Salaries", "Operations", "Access and manage team payroll.", isSensitive = true),

    REPORTS_VIEW("reports.view", "Operational Reports", "Reports", "View daily bay and task operational reports."),
    REPORTS_FINANCIAL("reports.financial", "Financial Reports", "Reports", "View revenue, profit, and expense summaries.", isSensitive = true),

    GARAGE_MANAGE("garage.manage", "Garage Settings", "Garage", "Manage garage profile, branches, and configuration.", isSensitive = true),
    SUBSCRIPTION_MANAGE("subscription.manage", "Manage Subscriptions", "Platform", "Manage SaaS plans and billing rules.", isSensitive = true),
    PLATFORM_MANAGE("platform.manage", "Platform Administration", "Platform", "Approve garages, manage all tenants, and audit logs.", isSensitive = true);

    companion object {
        fun fromKey(key: String): Permission? = entries.firstOrNull { it.key == key }

        /** Platform-level permissions that an Owner can NEVER grant or hold. */
        val PLATFORM_ONLY: Set<Permission> = setOf(SUBSCRIPTION_MANAGE, PLATFORM_MANAGE)
    }
}

enum class StaffDesignation(val label: String) {
    RECEPTIONIST("Receptionist"),
    SERVICE_ADVISOR("Service Advisor"),
    BILLING_STAFF("Billing Staff"),
    INVENTORY_STAFF("Inventory Staff"),
    MANAGER("Manager"),
    OFFICE_STAFF("Office Staff");

    fun defaultPermissions(): Set<Permission> = when (this) {
        RECEPTIONIST -> setOf(
            Permission.CUSTOMER_VIEW, Permission.CUSTOMER_CREATE, Permission.CUSTOMER_UPDATE,
            Permission.CUSTOMER_NOTES_MANAGE, Permission.CUSTOMER_COMMUNICATION,
            Permission.VEHICLE_VIEW, Permission.VEHICLE_CREATE, Permission.VEHICLE_CHECKIN,
            Permission.VEHICLE_HISTORY_VIEW,
            Permission.JOBCARD_VIEW, Permission.JOBCARD_CREATE,
            Permission.JOBCARD_STATUS_UPDATE, Permission.JOBCARD_DOCUMENTS_EXPORT,
            Permission.SERVICE_VIEW
        )
        SERVICE_ADVISOR -> setOf(
            Permission.CUSTOMER_VIEW, Permission.CUSTOMER_CREATE, Permission.CUSTOMER_UPDATE,
            Permission.CUSTOMER_NOTES_MANAGE, Permission.CUSTOMER_COMMUNICATION,
            Permission.VEHICLE_VIEW, Permission.VEHICLE_CREATE, Permission.VEHICLE_UPDATE,
            Permission.VEHICLE_CHECKIN, Permission.VEHICLE_INSPECTION, Permission.VEHICLE_PHOTOS_UPLOAD,
            Permission.VEHICLE_HISTORY_VIEW, Permission.VEHICLE_REMINDERS_MANAGE,
            Permission.JOBCARD_VIEW, Permission.JOBCARD_CREATE, Permission.JOBCARD_ASSIGN,
            Permission.JOBCARD_UPDATE, Permission.JOBCARD_INSPECT,
            Permission.JOBCARD_ESTIMATE_CREATE, Permission.JOBCARD_STATUS_UPDATE,
            Permission.JOBCARD_DOCUMENTS_EXPORT,
            Permission.SERVICE_VIEW,
            Permission.INVOICE_VIEW, Permission.INVOICE_CREATE,
            Permission.REPORTS_VIEW
        )
        BILLING_STAFF -> setOf(
            Permission.CUSTOMER_VIEW, Permission.VEHICLE_VIEW, Permission.JOBCARD_VIEW,
            Permission.JOBCARD_ESTIMATE_CREATE, Permission.JOBCARD_DOCUMENTS_EXPORT,
            Permission.SERVICE_VIEW,
            Permission.INVOICE_VIEW, Permission.INVOICE_CREATE, Permission.INVOICE_FINALIZE,
            Permission.PAYMENT_RECORD, Permission.REPORTS_VIEW
        )
        INVENTORY_STAFF -> setOf(
            Permission.VEHICLE_VIEW, Permission.JOBCARD_VIEW, Permission.SERVICE_VIEW,
            Permission.INVENTORY_VIEW, Permission.INVENTORY_MANAGE, Permission.REPORTS_VIEW
        )
        MANAGER -> setOf(
            Permission.CUSTOMER_VIEW, Permission.CUSTOMER_CREATE, Permission.CUSTOMER_UPDATE,
            Permission.VEHICLE_VIEW, Permission.VEHICLE_CREATE, Permission.VEHICLE_UPDATE,
            Permission.VEHICLE_CHECKIN, Permission.VEHICLE_INSPECTION, Permission.VEHICLE_PHOTOS_UPLOAD,
            Permission.VEHICLE_HISTORY_VIEW, Permission.VEHICLE_REMINDERS_MANAGE,
            Permission.JOBCARD_VIEW, Permission.JOBCARD_CREATE, Permission.JOBCARD_ASSIGN,
            Permission.JOBCARD_UPDATE, Permission.JOBCARD_INSPECT,
            Permission.JOBCARD_ESTIMATE_CREATE, Permission.JOBCARD_ESTIMATE_APPROVE,
            Permission.JOBCARD_STATUS_UPDATE, Permission.JOBCARD_COMPLETE,
            Permission.JOBCARD_QUALITY_CHECK, Permission.JOBCARD_DOCUMENTS_EXPORT,
            Permission.SERVICE_VIEW, Permission.SERVICE_CREATE, Permission.SERVICE_EDIT,
            Permission.INVENTORY_VIEW, Permission.INVOICE_VIEW, Permission.INVOICE_CREATE,
            Permission.ATTENDANCE_MANAGE, Permission.REPORTS_VIEW
        )
        OFFICE_STAFF -> setOf(
            Permission.CUSTOMER_VIEW, Permission.CUSTOMER_CREATE,
            Permission.VEHICLE_VIEW, Permission.JOBCARD_VIEW, Permission.SERVICE_VIEW,
            Permission.INVOICE_VIEW, Permission.REPORTS_VIEW
        )
    }

    companion object {
        fun safeParse(raw: String?): StaffDesignation =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: SERVICE_ADVISOR
    }
}

enum class MechanicSpecialization(val label: String) {
    CAR_MECHANIC("Car Mechanic"),
    BIKE_MECHANIC("Bike Mechanic"),
    AUTO_ELECTRICIAN("Auto Electrician"),
    AC_TECHNICIAN("AC Technician"),
    ENGINE_SPECIALIST("Engine Specialist"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): MechanicSpecialization =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: CAR_MECHANIC
    }
}

object RolePermissionPolicy {

    private val adminPermissions: Set<Permission> = Permission.entries.toSet()

    private val ownerPermissions: Set<Permission> = Permission.entries.toSet() - Permission.PLATFORM_ONLY

    private val defaultStaffPermissions: Set<Permission> = setOf(
        Permission.CUSTOMER_VIEW,
        Permission.CUSTOMER_CREATE,
        Permission.CUSTOMER_UPDATE,
        Permission.VEHICLE_VIEW,
        Permission.VEHICLE_CREATE,
        Permission.VEHICLE_UPDATE,
        Permission.VEHICLE_CHECKIN,
        Permission.VEHICLE_HISTORY_VIEW,
        Permission.JOBCARD_VIEW,
        Permission.JOBCARD_CREATE,
        Permission.JOBCARD_UPDATE,
        Permission.JOBCARD_INSPECT,
        Permission.JOBCARD_ESTIMATE_CREATE,
        Permission.JOBCARD_STATUS_UPDATE,
        Permission.JOBCARD_DOCUMENTS_EXPORT,
        Permission.SERVICE_VIEW,
        Permission.INVOICE_VIEW,
        Permission.INVOICE_CREATE,
        Permission.REPORTS_VIEW
    )

    private val defaultMechanicPermissions: Set<Permission> = setOf(
        Permission.VEHICLE_VIEW,
        Permission.VEHICLE_INSPECTION,
        Permission.VEHICLE_PHOTOS_UPLOAD,
        Permission.VEHICLE_HISTORY_VIEW,
        Permission.JOBCARD_VIEW,
        Permission.JOBCARD_UPDATE,
        Permission.JOBCARD_INSPECT,
        Permission.JOBCARD_STATUS_UPDATE,
        Permission.JOBCARD_COMPLETE,
        Permission.SERVICE_VIEW,
        Permission.INVENTORY_VIEW
    )

    private val defaultHelperPermissions: Set<Permission> = setOf(
        Permission.JOBCARD_VIEW,
        Permission.JOBCARD_UPDATE,
        Permission.JOBCARD_STATUS_UPDATE,
        Permission.JOBCARD_COMPLETE,
        Permission.SERVICE_VIEW
    )

    /** Strict upper boundary of permissions allowed to be granted to each role. */
    private val staffAssignableBoundary: Set<Permission> = defaultStaffPermissions + setOf(
        Permission.CUSTOMER_EXPORT,
        Permission.CUSTOMER_IMPORT,
        Permission.CUSTOMER_NOTES_MANAGE,
        Permission.CUSTOMER_COMMUNICATION,
        Permission.VEHICLE_INSPECTION,
        Permission.VEHICLE_PHOTOS_UPLOAD,
        Permission.VEHICLE_REMINDERS_MANAGE,
        Permission.JOBCARD_ASSIGN,
        Permission.JOBCARD_ESTIMATE_APPROVE,
        Permission.JOBCARD_QUALITY_CHECK,
        Permission.JOBCARD_COMPLETE,
        Permission.SERVICE_CREATE,
        Permission.SERVICE_EDIT,
        Permission.SERVICE_PRICE_MANAGE,
        Permission.SERVICE_ARCHIVE,
        Permission.INVENTORY_VIEW,
        Permission.INVENTORY_MANAGE,
        Permission.INVOICE_FINALIZE,
        Permission.PAYMENT_RECORD,
        Permission.ATTENDANCE_MANAGE
    )

    private val mechanicAssignableBoundary: Set<Permission> = defaultMechanicPermissions

    private val helperAssignableBoundary: Set<Permission> = defaultHelperPermissions

    fun defaultsFor(role: UserRole): Set<Permission> = when (role) {
        UserRole.ADMIN -> adminPermissions
        UserRole.OWNER -> ownerPermissions
        UserRole.STAFF -> defaultStaffPermissions
        UserRole.MECHANIC -> defaultMechanicPermissions
        UserRole.HELPER -> defaultHelperPermissions
    }

    fun assignableBoundaryFor(role: UserRole): Set<Permission> = when (role) {
        UserRole.ADMIN -> emptySet()
        UserRole.OWNER -> emptySet()
        UserRole.STAFF -> staffAssignableBoundary
        UserRole.MECHANIC -> mechanicAssignableBoundary
        UserRole.HELPER -> helperAssignableBoundary
    }

    fun sanitizeEffectivePermissions(role: UserRole, storedKeys: List<String>?): Set<Permission> {
        if (role == UserRole.ADMIN) return adminPermissions
        if (role == UserRole.OWNER) return ownerPermissions
        if (storedKeys == null) return defaultsFor(role)
        val boundary = assignableBoundaryFor(role)
        return storedKeys.mapNotNull { Permission.fromKey(it) }
            .filter { it in boundary }
            .toSet()
    }
}

/**
 * Immutable authorization snapshot for the signed-in user.
 */
data class AuthorizationContext(
    val uid: String,
    val role: UserRole,
    val garageId: String?,
    val active: Boolean,
    val permissions: Set<Permission>,
    val isPlatformAdmin: Boolean = false
)

object RbacRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_ADMIN_GARAGES = "admin/garages"
    const val ROUTE_OWNER_PERMISSIONS = "owner/permissions"
    const val ROUTE_TEAM = "owner/team"
    const val ROUTE_AUDIT_LOGS = "audit"
    const val ROUTE_CUSTOMERS = "customers"
    const val ROUTE_VEHICLES = "vehicles"
    const val ROUTE_JOBCARDS = "jobcards"
    const val ROUTE_SERVICES = "services"
    const val ROUTE_INVENTORY = "inventory"
    const val ROUTE_BILLING = "billing"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_DESIGN = "design"
    const val ROUTE_FIREBASE = "firebase"
    const val ROUTE_ROLE_MATRIX = "roles"
}

/**
 * Centralized authorization service.
 * Enforces active status, role boundaries, route access, and tenant isolation.
 */
object AuthorizationService {

    fun hasPermission(ctx: AuthorizationContext, permission: Permission): Boolean {
        if (!ctx.active) return false
        if (ctx.isPlatformAdmin && ctx.role == UserRole.ADMIN) return true
        return permission in ctx.permissions
    }

    fun hasAnyPermission(ctx: AuthorizationContext, permissions: Collection<Permission>): Boolean {
        if (!ctx.active || permissions.isEmpty()) return false
        return permissions.any { hasPermission(ctx, it) }
    }

    fun hasAllPermissions(ctx: AuthorizationContext, permissions: Collection<Permission>): Boolean {
        if (!ctx.active) return false
        return permissions.all { hasPermission(ctx, it) }
    }

    fun canAccessGarage(ctx: AuthorizationContext, targetGarageId: String): Boolean {
        if (!ctx.active || targetGarageId.isBlank()) return false
        if (ctx.isPlatformAdmin && ctx.role == UserRole.ADMIN) return true
        return ctx.garageId == targetGarageId
    }

    fun canGrantPermission(
        actor: AuthorizationContext,
        targetUserId: String,
        targetRole: UserRole,
        permission: Permission
    ): Boolean {
        if (!actor.active) return false
        // Prevent self-escalation of privileges
        if (actor.uid == targetUserId) return false
        // Owners/staff cannot alter Admin or Owner permissions
        if (targetRole == UserRole.ADMIN) return false
        if (targetRole == UserRole.OWNER && !actor.isPlatformAdmin) return false
        // Must have authority to manage staff or platform
        if (!hasAnyPermission(actor, listOf(Permission.STAFF_MANAGE, Permission.PLATFORM_MANAGE))) return false
        // Cannot grant platform-only permissions from non-admin accounts
        if (permission in Permission.PLATFORM_ONLY && !actor.isPlatformAdmin) return false
        // Target role boundary must permit this permission
        val boundary = RolePermissionPolicy.assignableBoundaryFor(targetRole)
        if (targetRole in setOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER) && permission !in boundary) {
            return false
        }
        // Actor cannot grant permissions beyond their own authority
        return hasPermission(actor, permission)
    }

    fun canAccessRoute(ctx: AuthorizationContext, route: String): Boolean {
        if (!ctx.active) return false
        return when (route) {
            RbacRoutes.ROUTE_DASHBOARD -> true
            RbacRoutes.ROUTE_ADMIN_GARAGES -> hasPermission(ctx, Permission.PLATFORM_MANAGE)
            RbacRoutes.ROUTE_OWNER_PERMISSIONS,
            RbacRoutes.ROUTE_TEAM -> hasAnyPermission(ctx, listOf(Permission.STAFF_MANAGE, Permission.PLATFORM_MANAGE))
            RbacRoutes.ROUTE_AUDIT_LOGS -> hasAnyPermission(ctx, listOf(Permission.GARAGE_MANAGE, Permission.PLATFORM_MANAGE))
            RbacRoutes.ROUTE_CUSTOMERS -> hasPermission(ctx, Permission.CUSTOMER_VIEW)
            RbacRoutes.ROUTE_VEHICLES -> hasPermission(ctx, Permission.VEHICLE_VIEW)
            RbacRoutes.ROUTE_JOBCARDS -> hasPermission(ctx, Permission.JOBCARD_VIEW)
            RbacRoutes.ROUTE_SERVICES -> hasPermission(ctx, Permission.SERVICE_VIEW)
            RbacRoutes.ROUTE_INVENTORY -> hasPermission(ctx, Permission.INVENTORY_VIEW)
            RbacRoutes.ROUTE_BILLING -> hasPermission(ctx, Permission.INVOICE_VIEW)
            RbacRoutes.ROUTE_REPORTS -> hasAnyPermission(ctx, listOf(Permission.REPORTS_VIEW, Permission.REPORTS_FINANCIAL))
            RbacRoutes.ROUTE_DESIGN,
            RbacRoutes.ROUTE_FIREBASE,
            RbacRoutes.ROUTE_ROLE_MATRIX -> hasAnyPermission(ctx, listOf(Permission.GARAGE_MANAGE, Permission.PLATFORM_MANAGE))
            else -> false
        }
    }
}
