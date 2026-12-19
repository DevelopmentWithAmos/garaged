package com.example

import com.example.core.auth.AuthorizationContext
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.auth.RbacRoutes
import com.example.core.auth.RolePermissionPolicy
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreServiceCategory
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.JobCardServiceSnapshot
import com.example.data.models.PackageIncludedServiceSnapshot
import com.example.data.models.ServiceAnalyticsCalculator
import com.example.data.models.ServiceCodeNormalizer
import com.example.data.models.ServiceDiscountType
import com.example.data.models.ServiceDuplicateDetector
import com.example.data.models.ServicePackageCalculator
import com.example.data.models.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceManagementTest {

    @Test
    fun uniqueServiceCodeSuggestionSkipsExisting() {
        val suggested = ServiceCodeNormalizer.suggestCode(
            categoryPrefix = "OIL",
            serviceName = "Synthetic Oil Change",
            existingCodes = listOf("OIL-001", "oil-002", "OIL_003")
        )
        assertEquals("OIL-003", suggested) // normalized OIL_003 != OIL-003
        val exact = ServiceCodeNormalizer.suggestCode(
            categoryPrefix = "OIL",
            serviceName = "Synthetic Oil Change",
            existingCodes = listOf("OIL-001", "OIL-002")
        )
        assertEquals("OIL-003", exact)
    }

    @Test
    fun duplicateDetectionCatchesMatchingCodeAndName() {
        val existing = listOf(
            FirestoreServiceItem(id = "s1", name = "Brake Pad Replacement", code = "BRK-001", categoryId = "cat_brake"),
            FirestoreServiceItem(id = "s2", name = "Old Flush", code = "BRK-002", categoryId = "cat_brake", archived = true)
        )
        assertNotNull(ServiceDuplicateDetector.findDuplicateByCode("brk-001", existing))
        assertNull(ServiceDuplicateDetector.findDuplicateByCode("BRK-001", existing, excludeId = "s1"))
        assertNotNull(ServiceDuplicateDetector.findDuplicateByName("  brake  pad replacement ", "cat_brake", existing))
        assertNull(ServiceDuplicateDetector.findDuplicateByName("Old Flush", "cat_brake", existing))
    }

    @Test
    fun packageCalculatorComputesDiscountsAndRejectsInvalidValues() {
        val included = listOf(
            PackageIncludedServiceSnapshot("s1", "OIL-001", "Oil Change", "Oil Change", 800.0, 45L),
            PackageIncludedServiceSnapshot("s2", "BRK-001", "Brake Check", "Brake Service", 400.0, 30L)
        )
        val pct = ServicePackageCalculator.calculate(included, ServiceDiscountType.PERCENTAGE, 10.0)
        assertNull(pct.validationError)
        assertEquals(1200.0, pct.individualTotal, 0.001)
        assertEquals(120.0, pct.discountAmount, 0.001)
        assertEquals(1080.0, pct.finalPrice, 0.001)
        assertEquals(75L, pct.totalDurationMinutes)

        val fixed = ServicePackageCalculator.calculate(included, ServiceDiscountType.FIXED, 200.0)
        assertNull(fixed.validationError)
        assertEquals(1000.0, fixed.finalPrice, 0.001)

        assertNotNull(ServicePackageCalculator.calculate(emptyList(), ServiceDiscountType.FIXED, 0.0).validationError)
        assertNotNull(ServicePackageCalculator.calculate(included, ServiceDiscountType.FIXED, -50.0).validationError)
        assertNotNull(ServicePackageCalculator.calculate(included, ServiceDiscountType.PERCENTAGE, 120.0).validationError)
        assertNotNull(ServicePackageCalculator.calculate(included, ServiceDiscountType.FIXED, 1500.0).validationError)
    }

    @Test
    fun bulkPriceUpdateModesStayNonNegative() {
        assertEquals(1100.0, ServicePackageCalculator.calculateBulkNewPrice(1000.0, "PERCENT_INCREASE", 10.0), 0.001)
        assertEquals(900.0, ServicePackageCalculator.calculateBulkNewPrice(1000.0, "PERCENT_DECREASE", 10.0), 0.001)
        assertEquals(1250.0, ServicePackageCalculator.calculateBulkNewPrice(1000.0, "FIXED_INCREASE", 250.0), 0.001)
        assertEquals(0.0, ServicePackageCalculator.calculateBulkNewPrice(100.0, "FIXED_DECREASE", 500.0), 0.001)
        assertEquals(750.0, ServicePackageCalculator.calculateBulkNewPrice(1000.0, "SET_FIXED", 750.0), 0.001)
    }

    @Test
    fun garageDrivenTaxRateAvoidsHardcodedAssumptions() {
        val srvDefault = FirestoreServiceItem(taxApplicable = true, useGarageTaxDefault = true, customTaxRatePercent = 18.0)
        assertEquals(12.0, srvDefault.effectiveTaxRate(garageGstEnabled = true, garageGstRatePercent = 12.0), 0.001)
        assertEquals(0.0, srvDefault.effectiveTaxRate(garageGstEnabled = false, garageGstRatePercent = 18.0), 0.001)

        val srvCustom = FirestoreServiceItem(taxApplicable = true, useGarageTaxDefault = false, customTaxRatePercent = 5.0)
        assertEquals(5.0, srvCustom.effectiveTaxRate(garageGstEnabled = false, garageGstRatePercent = 18.0), 0.001)

        val srvExempt = FirestoreServiceItem(taxApplicable = false, useGarageTaxDefault = true)
        assertEquals(0.0, srvExempt.effectiveTaxRate(garageGstEnabled = true, garageGstRatePercent = 18.0), 0.001)
    }

    @Test
    fun jobCardServiceSnapshotStaysImmutableAndArchivedUnavailable() {
        val activeSrv = FirestoreServiceItem(id = "s1", name = "Oil Change", code = "OIL-001", labourCharge = 650.0, active = true, archived = false)
        val archivedSrv = FirestoreServiceItem(id = "s2", name = "Legacy Tune", code = "LEG-001", labourCharge = 900.0, active = false, archived = true)
        assertTrue(activeSrv.isAvailableForNewJobs)
        assertFalse(archivedSrv.isAvailableForNewJobs)

        val snap = JobCardServiceSnapshot(
            sourceType = "SERVICE",
            serviceId = activeSrv.id,
            code = activeSrv.code,
            name = activeSrv.name,
            unitPrice = activeSrv.labourCharge,
            originalCatalogPrice = activeSrv.labourCharge
        )
        val map = snap.toMap()
        val updatedCatalog = activeSrv.copy(labourCharge = 999.0)
        val restored = JobCardServiceSnapshot.fromMap(map)
        assertEquals(650.0, restored.unitPrice, 0.001)
        assertEquals(999.0, updatedCatalog.labourCharge, 0.001)
    }

    @Test
    fun analyticsReturnEmptyWithoutHistoryAndRollUpSnapshots() {
        val empty = ServiceAnalyticsCalculator.compute(emptyList(), emptyList(), emptyList(), emptyList())
        assertFalse(empty.hasServiceHistory)
        assertEquals(0.0, empty.averageLabourCharge, 0.001)
        assertTrue(empty.mostPopularServices.isEmpty())

        val cat = FirestoreServiceCategory(id = "cat_oil", name = "Oil Change", active = true)
        val srv = FirestoreServiceItem(id = "s1", name = "Oil Change", code = "OIL-001", categoryId = "cat_oil", categoryName = "Oil Change", labourCharge = 700.0, active = true)
        val pkg = FirestoreServicePackage(id = "p1", name = "Basic Pack", packagePrice = 1200.0, active = true)
        val snapMap = JobCardServiceSnapshot(
            sourceType = "SERVICE", serviceId = "s1", code = "OIL-001", name = "Oil Change",
            categoryId = "cat_oil", categoryName = "Oil Change", unitPrice = 700.0, quantity = 1.0
        ).toMap()
        val jc = FirestoreJobCard(id = "jc1", selectedServices = listOf(snapMap), status = "DELIVERED", accumulatedWorkDurationMs = 3_600_000L)

        assertTrue(ServiceAnalyticsCalculator.isCategoryReferenced("cat_oil", "Oil Change", listOf(srv), listOf(jc)))
        val populated = ServiceAnalyticsCalculator.compute(listOf(srv), listOf(cat), listOf(pkg), listOf(jc))
        assertTrue(populated.hasServiceHistory)
        assertEquals(700.0, populated.averageLabourCharge, 0.001)
        assertEquals(60L, populated.averageCompletionMinutes)
        assertEquals(700.0, populated.revenueByService.first().revenue, 0.001)
    }

    @Test
    fun rbacEnforcesServicePermissionsAndGarageIsolation() {
        val ownerCtx = AuthorizationContext("o1", UserRole.OWNER, "g1", true, RolePermissionPolicy.defaultsFor(UserRole.OWNER))
        val staffCtx = AuthorizationContext("s1", UserRole.STAFF, "g1", true, RolePermissionPolicy.defaultsFor(UserRole.STAFF))
        val mechCtx = AuthorizationContext("m1", UserRole.MECHANIC, "g1", true, RolePermissionPolicy.defaultsFor(UserRole.MECHANIC))
        val helperCtx = AuthorizationContext("h1", UserRole.HELPER, "g1", true, RolePermissionPolicy.defaultsFor(UserRole.HELPER))

        assertTrue(AuthorizationService.hasPermission(ownerCtx, Permission.SERVICE_PRICE_MANAGE))
        assertTrue(AuthorizationService.hasPermission(ownerCtx, Permission.SERVICE_ARCHIVE))
        assertTrue(AuthorizationService.canAccessGarage(ownerCtx, "g1"))
        assertFalse(AuthorizationService.canAccessGarage(ownerCtx, "g2"))

        // Staff default can VIEW only — no unauthorized edits or price changes
        assertTrue(AuthorizationService.hasPermission(staffCtx, Permission.SERVICE_VIEW))
        assertTrue(AuthorizationService.canAccessRoute(staffCtx, RbacRoutes.ROUTE_SERVICES))
        assertFalse(AuthorizationService.hasPermission(staffCtx, Permission.SERVICE_CREATE))
        assertFalse(AuthorizationService.hasPermission(staffCtx, Permission.SERVICE_PRICE_MANAGE))
        assertFalse(AuthorizationService.hasPermission(staffCtx, Permission.SERVICE_ARCHIVE))

        // Mechanic & Helper read-only access
        assertTrue(AuthorizationService.hasPermission(mechCtx, Permission.SERVICE_VIEW))
        assertFalse(AuthorizationService.hasPermission(mechCtx, Permission.SERVICE_EDIT))
        assertTrue(AuthorizationService.hasPermission(helperCtx, Permission.SERVICE_VIEW))
        assertFalse(AuthorizationService.hasPermission(helperCtx, Permission.SERVICE_PRICE_MANAGE))
    }
}
