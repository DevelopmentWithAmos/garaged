package com.example.features.services

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreServiceCategory
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.FirestoreServicePriceHistory
import com.example.data.models.FirestoreSparePart
import com.example.data.models.ServiceAnalyticsCalculator
import com.example.data.models.ServiceRequiredPart
import com.example.data.models.ServiceSortOption
import com.example.data.models.PackageIncludedServiceSnapshot
import com.example.data.models.ServiceDiscountType
import com.example.features.rbac.SelectablePillChip
import com.example.features.vehicles.VehiclePhotoStorageHelper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceManagementScreen(
    garageId: String,
    categories: List<FirestoreServiceCategory>,
    services: List<FirestoreServiceItem>,
    packages: List<FirestoreServicePackage>,
    priceHistory: List<FirestoreServicePriceHistory>,
    jobCards: List<FirestoreJobCard>,
    inventoryParts: List<FirestoreSparePart>,
    garageGstEnabled: Boolean,
    garageGstRatePercent: Double,
    canCreate: Boolean,
    canEdit: Boolean,
    canManagePricing: Boolean,
    canArchive: Boolean,
    isBusy: Boolean,
    bottomPadding: Dp,
    onSeedCategories: () -> Unit,
    onSaveCategory: (FirestoreServiceCategory?, String, String, String, String, Boolean) -> Unit,
    onToggleArchiveCategory: (FirestoreServiceCategory, Boolean) -> Unit,
    onDeleteUnusedCategory: (FirestoreServiceCategory) -> Unit,
    onSaveService: (
        existing: FirestoreServiceItem?,
        name: String,
        code: String,
        categoryId: String,
        categoryName: String,
        description: String,
        vehicleTypes: List<String>,
        applicableMakeModel: String,
        labourCharge: Double,
        estimatedDurationMinutes: Long,
        taxApplicable: Boolean,
        useGarageTaxDefault: Boolean,
        customTaxRatePercent: Double,
        checklist: List<String>,
        requiredParts: List<ServiceRequiredPart>,
        iconKey: String,
        imageLocalPath: String,
        active: Boolean,
        draft: Boolean
    ) -> Unit,
    onToggleArchiveService: (FirestoreServiceItem, Boolean) -> Unit,
    onUpdateSinglePrice: (FirestoreServiceItem, Double, Long, String) -> Unit,
    onBulkUpdatePrices: (List<FirestoreServiceItem>, String, Double, Long, String) -> Unit,
    onSavePackage: (
        existing: FirestoreServicePackage?,
        name: String,
        code: String,
        description: String,
        included: List<PackageIncludedServiceSnapshot>,
        discountType: ServiceDiscountType,
        discountValue: Double,
        vehicleTypes: List<String>,
        validFromMs: Long,
        validUntilMs: Long,
        active: Boolean
    ) -> Unit,
    onToggleArchivePackage: (FirestoreServicePackage, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var innerTab by remember { mutableIntStateOf(0) } // 0=Catalog, 1=Categories, 2=Packages, 3=Pricing, 4=Analytics, 5=AI
    var query by remember { mutableStateOf("") }
    var categoryFilterId by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var sortOption by remember { mutableStateOf(ServiceSortOption.NAME) }
    var gridMode by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(20) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<FirestoreServiceCategory?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<FirestoreServiceItem?>(null) }
    var showPackageDialog by remember { mutableStateOf(false) }
    var editingPackage by remember { mutableStateOf<FirestoreServicePackage?>(null) }
    var priceTargetService by remember { mutableStateOf<FirestoreServiceItem?>(null) }
    var showBulkPriceDialog by remember { mutableStateOf(false) }

    val metrics = remember(services, categories, packages, jobCards) {
        ServiceAnalyticsCalculator.compute(services, categories, packages, jobCards)
    }
    val filteredServices = remember(services, query, categoryFilterId, statusFilter, sortOption) {
        ServiceAnalyticsCalculator.filterAndSortServices(services, query, categoryFilterId, statusFilter, sortOption)
    }
    val pagedServices = remember(filteredServices, visibleCount) { filteredServices.take(visibleCount) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Catalog", "Categories", "Packages", "Pricing", "Analytics", "Assistant").forEachIndexed { idx, label ->
                SelectablePillChip(label, innerTab == idx, { innerTab = idx })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("service_mgmt_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            when (innerTab) {
                0 -> {
                    item(key = "srv_kpis") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ServiceKpiCard("Active Services", "${metrics.totalActiveServices}", "Avg ${formatServiceMoney(metrics.averageLabourCharge)}", Modifier.weight(1f))
                                ServiceKpiCard("Inactive / Draft", "${metrics.totalInactiveServices} / ${metrics.totalDraftServices}", "${metrics.totalArchivedServices} archived", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ServiceKpiCard("Categories & Pkgs", "${metrics.activeCategoryCount} / ${metrics.activePackageCount}", "Garage configured", Modifier.weight(1f))
                                ServiceKpiCard("Recent Updates", "${metrics.recentlyAddedCount} new", "${metrics.recentlyUpdatedPriceCount} repriced (30d)", Modifier.weight(1f))
                            }
                        }
                    }

                    if (canCreate) {
                        item(key = "srv_add_row") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton(
                                    text = "Add Service",
                                    leadingIcon = Icons.Outlined.Add,
                                    onClick = { editingService = null; showServiceDialog = true },
                                    modifier = Modifier.weight(1f).testTag("srv_add_service_btn")
                                )
                                if (categories.isEmpty()) {
                                    SecondaryButton(
                                        text = "Seed Categories",
                                        leadingIcon = Icons.Outlined.AutoFixHigh,
                                        onClick = onSeedCategories,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "srv_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                ModernTextField(
                                    value = query,
                                    onValueChange = { query = it; visibleCount = 20 },
                                    label = "Search Services",
                                    placeholder = "Name, code, model, category",
                                    leadingIcon = Icons.Outlined.Search,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { gridMode = !gridMode }) {
                                    Icon(
                                        if (gridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                        contentDescription = "Toggle grid or list view",
                                        tint = PrimaryNavy
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ALL" to "All", "ACTIVE" to "Active", "INACTIVE" to "Inactive", "DRAFT" to "Drafts", "ARCHIVED" to "Archived").forEach { (k, label) ->
                                    SelectablePillChip(label, statusFilter == k, { statusFilter = k; visibleCount = 20 })
                                }
                            }
                            if (categories.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SelectablePillChip("All Categories", categoryFilterId.isBlank(), { categoryFilterId = ""; visibleCount = 20 })
                                    categories.filter { !it.archived }.forEach { cat ->
                                        SelectablePillChip(cat.name, categoryFilterId == cat.id, { categoryFilterId = cat.id; visibleCount = 20 })
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ServiceSortOption.entries.forEach { opt ->
                                    SelectablePillChip(opt.label, sortOption == opt, { sortOption = opt })
                                }
                            }
                        }
                    }

                    if (metrics.mostPopularServices.isNotEmpty()) {
                        item(key = "srv_popular_strip") {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Text("Most Selected Services", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    metrics.mostPopularServices.take(4).forEach { pop ->
                                        StatusBadge("${pop.name} (${pop.selectionCount}x)", BadgeTone.INFO, showDot = false)
                                    }
                                }
                            }
                        }
                    }

                    if (pagedServices.isEmpty()) {
                        item(key = "srv_empty") {
                            EmptyState(
                                title = if (services.isEmpty()) "No Services Configured Yet" else "No Matching Services",
                                message = if (services.isEmpty()) "Add your garage's real services, labour charges, durations, and optional checklists." else "Try adjusting your search or filter selections."
                            )
                        }
                    } else if (gridMode) {
                        val rows = pagedServices.chunked(2)
                        items(rows.size, key = { "grid_$it" }) { rIdx ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows[rIdx].forEach { srv ->
                                    ServiceCatalogCard(
                                        service = srv,
                                        garageGstEnabled = garageGstEnabled,
                                        garageGstRatePercent = garageGstRatePercent,
                                        canEdit = canEdit,
                                        canManagePricing = canManagePricing,
                                        canArchive = canArchive,
                                        onEdit = { editingService = srv; showServiceDialog = true },
                                        onEditPrice = { priceTargetService = srv },
                                        onToggleArchive = { onToggleArchiveService(srv, !srv.archived) },
                                        modifier = Modifier.weight(1f),
                                        compact = true
                                    )
                                }
                                if (rows[rIdx].size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(pagedServices, key = { it.id }) { srv ->
                            ServiceCatalogCard(
                                service = srv,
                                garageGstEnabled = garageGstEnabled,
                                garageGstRatePercent = garageGstRatePercent,
                                canEdit = canEdit,
                                canManagePricing = canManagePricing,
                                canArchive = canArchive,
                                onEdit = { editingService = srv; showServiceDialog = true },
                                onEditPrice = { priceTargetService = srv },
                                onToggleArchive = { onToggleArchiveService(srv, !srv.archived) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (filteredServices.size > visibleCount) {
                        item(key = "srv_load_more") {
                            SecondaryButton(
                                text = "Load More (${filteredServices.size - visibleCount} remaining)",
                                onClick = { visibleCount += 20 },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                1 -> {
                    if (canCreate) {
                        item(key = "cat_actions") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton(
                                    text = "Add Category",
                                    leadingIcon = Icons.Outlined.Add,
                                    onClick = { editingCategory = null; showCategoryDialog = true },
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryButton(
                                    text = "Seed Standard (16)",
                                    leadingIcon = Icons.Outlined.AutoFixHigh,
                                    onClick = onSeedCategories,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (categories.isEmpty()) {
                        item(key = "cat_empty") {
                            EmptyState(
                                title = "No Categories Yet",
                                message = "Use 'Seed Standard (16)' to populate General Service, Oil Change, Brake Service, AC Repair, and more — then customize them."
                            )
                        }
                    } else {
                        items(categories, key = { it.id }) { cat ->
                            val referenced = remember(cat, services, jobCards) {
                                ServiceAnalyticsCalculator.isCategoryReferenced(cat.id, cat.name, services, jobCards)
                            }
                            val countInCat = services.count { it.categoryId == cat.id && !it.archived }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(ElectricBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(serviceIconForKey(cat.iconKey), contentDescription = cat.name, tint = ElectricBlue)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text("Prefix: ${cat.codePrefix} • $countInCat service(s)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                        if (cat.description.isNotBlank()) Text(cat.description, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                    StatusBadge(if (cat.archived) "Archived" else if (cat.active) "Active" else "Off", if (cat.active && !cat.archived) BadgeTone.SUCCESS else BadgeTone.NEUTRAL, showDot = false)
                                }
                                if (canEdit || canArchive) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (canEdit && !cat.archived) {
                                            SecondaryButton(text = "Edit", leadingIcon = Icons.Outlined.Edit, onClick = { editingCategory = cat; showCategoryDialog = true }, modifier = Modifier.weight(1f))
                                        }
                                        if (canArchive) {
                                            if (!referenced && !cat.archived) {
                                                SecondaryButton(text = "Delete", leadingIcon = Icons.Outlined.DeleteOutline, onClick = { onDeleteUnusedCategory(cat) }, modifier = Modifier.weight(1f))
                                            } else {
                                                SecondaryButton(
                                                    text = if (cat.archived) "Restore" else "Archive",
                                                    leadingIcon = if (cat.archived) Icons.Outlined.RestoreFromTrash else Icons.Outlined.Archive,
                                                    onClick = { onToggleArchiveCategory(cat, !cat.archived) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                    if (referenced && !cat.archived) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Referenced by services or job cards — delete locked; archive safely instead.", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> servicePackagesTab(
                    packages = packages,
                    canCreate = canCreate,
                    canEdit = canEdit,
                    canArchive = canArchive,
                    onCreatePackage = { editingPackage = null; showPackageDialog = true },
                    onEditPackage = { editingPackage = it; showPackageDialog = true },
                    onToggleArchivePackage = onToggleArchivePackage
                )

                3 -> servicePricingTab(
                    services = services,
                    history = priceHistory,
                    canManagePricing = canManagePricing,
                    onEditSinglePrice = { priceTargetService = it },
                    onOpenBulkUpdate = { showBulkPriceDialog = true }
                )

                4 -> serviceAnalyticsTab(metrics = metrics)

                5 -> serviceAiAssistantUnavailableTab()
            }
        }
    }

    if (showCategoryDialog) {
        AddEditServiceCategoryDialog(
            existing = editingCategory,
            isBusy = isBusy,
            onDismiss = { showCategoryDialog = false; editingCategory = null },
            onSave = { name, desc, icon, prefix, act ->
                onSaveCategory(editingCategory, name, desc, icon, prefix, act)
                showCategoryDialog = false; editingCategory = null
            }
        )
    }

    if (showServiceDialog) {
        AddEditServiceDialog(
            garageId = garageId,
            existing = editingService,
            categories = categories,
            allServices = services,
            inventoryParts = inventoryParts,
            garageGstEnabled = garageGstEnabled,
            garageGstRatePercent = garageGstRatePercent,
            canManagePricing = canManagePricing,
            isBusy = isBusy,
            onDismiss = { showServiceDialog = false; editingService = null },
            onSave = { name, code, catId, catName, desc, vTypes, mm, labour, dur, taxApp, useDef, customTax, cl, parts, icon, img, act, draft ->
                onSaveService(editingService, name, code, catId, catName, desc, vTypes, mm, labour, dur, taxApp, useDef, customTax, cl, parts, icon, img, act, draft)
                showServiceDialog = false; editingService = null
            }
        )
    }

    if (showPackageDialog) {
        AddEditServicePackageDialog(
            existing = editingPackage,
            availableServices = services,
            isBusy = isBusy,
            onDismiss = { showPackageDialog = false; editingPackage = null },
            onSave = { name, code, desc, included, dType, dVal, vTypes, vf, vu, act ->
                onSavePackage(editingPackage, name, code, desc, included, dType, dVal, vTypes, vf, vu, act)
                showPackageDialog = false; editingPackage = null
            }
        )
    }

    priceTargetService?.let { srv ->
        UpdateSingleServicePriceDialog(
            service = srv,
            isBusy = isBusy,
            onDismiss = { priceTargetService = null },
            onSave = { np, eff, rsn ->
                onUpdateSinglePrice(srv, np, eff, rsn)
                priceTargetService = null
            }
        )
    }

    if (showBulkPriceDialog) {
        BulkPriceUpdateDialog(
            services = services,
            isBusy = isBusy,
            onDismiss = { showBulkPriceDialog = false },
            onApply = { targets, mode, amt, eff, rsn ->
                onBulkUpdatePrices(targets, mode, amt, eff, rsn)
                showBulkPriceDialog = false
            }
        )
    }
}

@Composable
private fun ServiceKpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = 12.dp) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
    }
}

@Composable
private fun ServiceCatalogCard(
    service: FirestoreServiceItem,
    garageGstEnabled: Boolean,
    garageGstRatePercent: Double,
    canEdit: Boolean,
    canManagePricing: Boolean,
    canArchive: Boolean,
    onEdit: () -> Unit,
    onEditPrice: () -> Unit,
    onToggleArchive: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val effectiveTax = service.effectiveTaxRate(garageGstEnabled, garageGstRatePercent)
    GlassCard(modifier = modifier, contentPadding = 12.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            val bmp: Bitmap? = remember(service.imageLocalPath) {
                if (service.imageLocalPath.isNotBlank()) VehiclePhotoStorageHelper.loadLocalBitmap(service.imageLocalPath) else null
            }
            if (bmp != null) {
                Image(bmp.asImageBitmap(), contentDescription = service.name, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(ElectricBlueSoft), contentAlignment = Alignment.Center) {
                    Icon(serviceIconForKey(service.iconKey), contentDescription = service.name, tint = ElectricBlue)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(service.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy, maxLines = if (compact) 2 else 1)
                Text("${service.code} • ${service.categoryName}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                Text(
                    "${ServiceAnalyticsCalculator.formatDurationMinutes(service.estimatedDurationMinutes)} • GST ${if (service.taxApplicable) "${effectiveTax}%" else "Exempt"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
            if (!compact) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatServiceMoney(service.labourCharge), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                    StatusBadge(
                        label = when {
                            service.archived -> "Archived"
                            service.draft -> "Draft"
                            service.active -> "Active"
                            else -> "Inactive"
                        },
                        tone = when {
                            service.archived -> BadgeTone.NEUTRAL
                            service.draft -> BadgeTone.WARNING
                            service.active -> BadgeTone.SUCCESS
                            else -> BadgeTone.WARNING
                        },
                        showDot = false
                    )
                }
            }
        }
        if (compact) {
            Spacer(Modifier.height(6.dp))
            Text(formatServiceMoney(service.labourCharge), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
        } else if (service.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(service.description, style = MaterialTheme.typography.bodySmall, color = SecondaryText, maxLines = 2)
        }
        if (canEdit || canManagePricing || canArchive) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canEdit && !service.archived) {
                    SecondaryButton(text = "Edit", leadingIcon = Icons.Outlined.Edit, onClick = onEdit, modifier = Modifier.weight(1f))
                }
                if (canManagePricing && !service.archived) {
                    SecondaryButton(text = "Price", leadingIcon = Icons.Outlined.PriceChange, onClick = onEditPrice, modifier = Modifier.weight(1f))
                }
                if (canArchive) {
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            if (service.archived) Icons.Outlined.RestoreFromTrash else Icons.Outlined.Archive,
                            contentDescription = if (service.archived) "Restore service" else "Archive service",
                            tint = if (service.archived) StatusSuccess else StatusError
                        )
                    }
                }
            }
        }
    }
}
