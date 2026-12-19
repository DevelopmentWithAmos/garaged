package com.example

import com.example.core.auth.AuthorizationContext
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.auth.RbacRoutes
import com.example.core.auth.RolePermissionPolicy
import com.example.core.auth.StaffDesignation
import com.example.data.models.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RbacAuthorizationTest {

    private fun ctx(
        uid: String,
        role: UserRole,
        garageId: String? = "garage_1",
        active: Boolean = true,
        permissions: Set<Permission> = RolePermissionPolicy.defaultsFor(role),
        isPlatformAdmin: Boolean = false
    ) = AuthorizationContext(
        uid = uid,
        role = role,
        garageId = garageId,
        active = active,
        permissions = permissions,
        isPlatformAdmin = isPlatformAdmin
    )

    @Test
    fun admin_hasPlatformAccessAndAllPermissions() {
        val admin = ctx("admin_1", UserRole.ADMIN, garageId = null, isPlatformAdmin = true)
        assertTrue(AuthorizationService.hasPermission(admin, Permission.PLATFORM_MANAGE))
        assertTrue(AuthorizationService.hasPermission(admin, Permission.SUBSCRIPTION_MANAGE))
        assertTrue(AuthorizationService.hasAllPermissions(admin, Permission.entries))
        assertTrue(AuthorizationService.canAccessRoute(admin, RbacRoutes.ROUTE_ADMIN_GARAGES))
        assertTrue(AuthorizationService.canAccessGarage(admin, "any_garage_id"))
    }

    @Test
    fun owner_cannotHoldOrGrantPlatformOnlyPermissions() {
        val owner = ctx("owner_1", UserRole.OWNER)
        assertFalse(AuthorizationService.hasPermission(owner, Permission.PLATFORM_MANAGE))
        assertFalse(AuthorizationService.hasPermission(owner, Permission.SUBSCRIPTION_MANAGE))
        assertFalse(AuthorizationService.canAccessRoute(owner, RbacRoutes.ROUTE_ADMIN_GARAGES))
        assertTrue(AuthorizationService.canAccessRoute(owner, RbacRoutes.ROUTE_OWNER_PERMISSIONS))
        assertFalse(
            AuthorizationService.canGrantPermission(
                actor = owner,
                targetUserId = "staff_1",
                targetRole = UserRole.STAFF,
                permission = Permission.PLATFORM_MANAGE
            )
        )
        assertFalse(
            AuthorizationService.canGrantPermission(
                actor = owner,
                targetUserId = "staff_1",
                targetRole = UserRole.STAFF,
                permission = Permission.SUBSCRIPTION_MANAGE
            )
        )
    }

    @Test
    fun owner_cannotSelfEscalateOrEditAdminOrOtherOwner() {
        val owner = ctx("owner_1", UserRole.OWNER)
        assertFalse(
            AuthorizationService.canGrantPermission(owner, "owner_1", UserRole.OWNER, Permission.STAFF_MANAGE)
        )
        assertFalse(
            AuthorizationService.canGrantPermission(owner, "owner_2", UserRole.OWNER, Permission.CUSTOMER_VIEW)
        )
        assertFalse(
            AuthorizationService.canGrantPermission(owner, "admin_1", UserRole.ADMIN, Permission.CUSTOMER_VIEW)
        )
    }

    @Test
    fun inactiveUser_isBlockedEverywhere() {
        val inactiveOwner = ctx("owner_1", UserRole.OWNER, active = false)
        assertFalse(AuthorizationService.hasPermission(inactiveOwner, Permission.CUSTOMER_VIEW))
        assertFalse(AuthorizationService.hasAnyPermission(inactiveOwner, listOf(Permission.JOBCARD_VIEW)))
        assertFalse(AuthorizationService.canAccessRoute(inactiveOwner, RbacRoutes.ROUTE_DASHBOARD))
        assertFalse(AuthorizationService.canAccessGarage(inactiveOwner, "garage_1"))
    }

    @Test
    fun crossGarageIsolation_blocksForeignTenants() {
        val owner = ctx("owner_1", UserRole.OWNER, garageId = "garage_1")
        assertTrue(AuthorizationService.canAccessGarage(owner, "garage_1"))
        assertFalse(AuthorizationService.canAccessGarage(owner, "garage_2"))
    }

    @Test
    fun staffDesignationDefaults_andOwnerGrantingWithinBoundary() {
        val owner = ctx("owner_1", UserRole.OWNER)
        val billingPerms = StaffDesignation.BILLING_STAFF.defaultPermissions()
        assertTrue(Permission.INVOICE_FINALIZE in billingPerms)
        assertTrue(Permission.PAYMENT_RECORD in billingPerms)
        assertFalse(Permission.SALARY_MANAGE in billingPerms)

        assertTrue(
            AuthorizationService.canGrantPermission(owner, "staff_1", UserRole.STAFF, Permission.PAYMENT_RECORD)
        )
        assertFalse(
            AuthorizationService.canGrantPermission(owner, "staff_1", UserRole.STAFF, Permission.SALARY_MANAGE)
        )
    }

    @Test
    fun mechanicAndHelper_cannotAccessBillingOrAdminRoutes() {
        val mechanic = ctx("mech_1", UserRole.MECHANIC)
        assertTrue(AuthorizationService.hasPermission(mechanic, Permission.JOBCARD_UPDATE))
        assertTrue(AuthorizationService.canAccessRoute(mechanic, RbacRoutes.ROUTE_JOBCARDS))
        assertFalse(AuthorizationService.canAccessRoute(mechanic, RbacRoutes.ROUTE_BILLING))
        assertFalse(AuthorizationService.canAccessRoute(mechanic, RbacRoutes.ROUTE_OWNER_PERMISSIONS))

        val helper = ctx("helper_1", UserRole.HELPER)
        assertTrue(AuthorizationService.hasPermission(helper, Permission.JOBCARD_COMPLETE))
        assertFalse(AuthorizationService.hasPermission(helper, Permission.INVOICE_VIEW))
        assertFalse(AuthorizationService.canAccessRoute(helper, RbacRoutes.ROUTE_INVENTORY))
        assertFalse(AuthorizationService.canAccessRoute(helper, RbacRoutes.ROUTE_ADMIN_GARAGES))
    }

    @Test
    fun sanitizeEffectivePermissions_stripsUnauthorizedInjectedKeys() {
        val injected = listOf(
            Permission.JOBCARD_VIEW.key,
            Permission.PLATFORM_MANAGE.key,
            Permission.INVOICE_FINALIZE.key,
            "unknown.permission"
        )
        val cleaned = RolePermissionPolicy.sanitizeEffectivePermissions(UserRole.MECHANIC, injected)
        assertTrue(Permission.JOBCARD_VIEW in cleaned)
        assertFalse(Permission.PLATFORM_MANAGE in cleaned)
        assertFalse(Permission.INVOICE_FINALIZE in cleaned)
    }
}
