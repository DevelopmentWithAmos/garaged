package com.example.features.services

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreServiceCategory
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreSparePart
import com.example.data.models.SERVICE_ICON_KEYS
import com.example.data.models.ServiceCodeNormalizer
import com.example.data.models.ServiceDuplicateDetector
import com.example.data.models.ServiceRequiredPart
import com.example.data.models.ServiceVehicleType
import com.example.features.rbac.SelectablePillChip
import com.example.features.vehicles.VehiclePhotoStorageHelper
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditServiceCategoryDialog(
    existing: FirestoreServiceCategory?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, iconKey: String, prefix: String, active: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "build") }
    var prefix by remember { mutableStateOf(existing?.codePrefix ?: "SRV") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (existing == null) "Add Service Category" else "Edit Service Category",
                color = PrimaryNavy,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(name, { name = it; error = null }, "Category Name *", "e.g., Brake Service", modifier = Modifier.testTag("srv_cat_name_input"))
                ModernTextField(prefix, { prefix = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(4) }, "Code Prefix", "e.g., BRK")
                ModernTextField(description, { description = it }, "Description", "Short overview of services in this category", singleLine = false)
                Text("Category Icon", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SERVICE_ICON_KEYS.forEach { (key, label) ->
                        SelectablePillChip(label = label, selected = iconKey == key, onClick = { iconKey = key })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active", style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = if (existing == null) "Add Category" else "Save",
                isLoading = isBusy,
                onClick = {
                    if (name.trim().length < 2) error = "Enter at least 2 characters for the category name."
                    else onSave(name.trim(), description.trim(), iconKey, prefix.ifBlank { "SRV" }, active)
                },
                modifier = Modifier.testTag("srv_cat_save_btn")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditServiceDialog(
    garageId: String,
    existing: FirestoreServiceItem?,
    categories: List<FirestoreServiceCategory>,
    allServices: List<FirestoreServiceItem>,
    inventoryParts: List<FirestoreSparePart>,
    garageGstEnabled: Boolean,
    garageGstRatePercent: Double,
    canManagePricing: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    val activeCats = remember(categories) { categories.filter { !it.archived } }

    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var selectedCatId by remember { mutableStateOf(existing?.categoryId ?: activeCats.firstOrNull()?.id.orEmpty()) }
    val selectedCat = activeCats.firstOrNull { it.id == selectedCatId }
    var code by remember {
        mutableStateOf(
            existing?.code ?: ServiceCodeNormalizer.suggestCode(
                selectedCat?.codePrefix ?: "SRV",
                "",
                allServices.map { it.code }
            )
        )
    }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    val selectedVehicleTypes = remember {
        mutableStateListOf<String>().apply {
            addAll(existing?.vehicleTypes?.ifEmpty { listOf(ServiceVehicleType.CAR.name) } ?: listOf(ServiceVehicleType.CAR.name))
        }
    }
    var makeModel by remember { mutableStateOf(existing?.applicableMakeModel.orEmpty()) }
    var labourText by remember { mutableStateOf(if (existing != null) existing.labourCharge.toString() else "") }
    var durationText by remember { mutableStateOf((existing?.estimatedDurationMinutes ?: 60L).toString()) }
    var taxApplicable by remember { mutableStateOf(existing?.taxApplicable ?: garageGstEnabled) }
    var useGarageTaxDefault by remember { mutableStateOf(existing?.useGarageTaxDefault ?: true) }
    var customTaxText by remember { mutableStateOf((existing?.customTaxRatePercent ?: garageGstRatePercent).toString()) }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: selectedCat?.iconKey ?: "build") }
    var imageLocalPath by remember { mutableStateOf(existing?.imageLocalPath.orEmpty()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    val checklistItems = remember { mutableStateListOf<String>().apply { existing?.checklist?.let { addAll(it) } } }
    var newCheckText by remember { mutableStateOf("") }

    val requiredParts = remember { mutableStateListOf<ServiceRequiredPart>().apply { existing?.parsedRequiredParts?.let { addAll(it) } } }
    var partNameInput by remember { mutableStateOf("") }
    var partQtyInput by remember { mutableStateOf("1") }
    var selectedPartId by remember { mutableStateOf("") }
    var selectedPartSku by remember { mutableStateOf("") }

    var error by remember { mutableStateOf<String?>(null) }

    val dupCode = remember(code, allServices, existing?.id) {
        ServiceDuplicateDetector.findDuplicateByCode(code, allServices, existing?.id.orEmpty())
    }
    val dupName = remember(name, selectedCatId, allServices, existing?.id) {
        ServiceDuplicateDetector.findDuplicateByName(name, selectedCatId, allServices, existing?.id.orEmpty())
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val saved = VehiclePhotoStorageHelper.saveCompressedFromUri(
                context = context,
                garageId = garageId,
                vehicleId = "services",
                uri = uri,
                category = "SERVICE",
                caption = name.ifBlank { "Service" },
                uploadedByName = ""
            ).getOrNull()
            if (saved != null) imageLocalPath = saved.localPath
        }
    }

    val priceLocked = existing != null && !canManagePricing

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (existing == null) "Add Service" else "Edit Service • ${existing.code}",
                color = PrimaryNavy,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(name, { name = it; error = null }, "Service Name *", "e.g., Synthetic Oil Change", modifier = Modifier.testTag("srv_name_input"))
                if (dupName != null) {
                    StatusBadge("Similar service exists: ${dupName.name} (${dupName.code})", BadgeTone.WARNING, showDot = false)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModernTextField(code, { code = it.uppercase(); error = null }, "Service Code *", "OIL-001", modifier = Modifier.weight(1f).testTag("srv_code_input"))
                    IconButton(onClick = {
                        code = ServiceCodeNormalizer.suggestCode(selectedCat?.codePrefix ?: "SRV", name, allServices.map { it.code })
                    }) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = "Suggest unique code", tint = ElectricBlue)
                    }
                }
                if (dupCode != null) {
                    Text("Code '${code.trim()}' already belongs to ${dupCode.name}. Choose a unique code.", style = MaterialTheme.typography.labelSmall, color = StatusError)
                }

                Text("Category *", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                if (activeCats.isEmpty()) {
                    Text("No categories yet. Seed standard categories from the Categories tab first.", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                } else {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeCats.forEach { cat ->
                            SelectablePillChip(cat.name, selectedCatId == cat.id, {
                                selectedCatId = cat.id
                                if (existing == null) {
                                    iconKey = cat.iconKey
                                    code = ServiceCodeNormalizer.suggestCode(cat.codePrefix, name, allServices.map { it.code })
                                }
                            })
                        }
                    }
                }

                ModernTextField(description, { description = it }, "Description", "Scope of work included", singleLine = false)

                Text("Applicable Vehicle Types *", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ServiceVehicleType.entries.forEach { vt ->
                        val isSel = vt.name in selectedVehicleTypes
                        SelectablePillChip(vt.label, isSel, {
                            if (isSel && selectedVehicleTypes.size > 1) selectedVehicleTypes.remove(vt.name)
                            else if (!isSel) selectedVehicleTypes.add(vt.name)
                        })
                    }
                }
                ModernTextField(makeModel, { makeModel = it }, "Applicable Make / Model (Optional)", "e.g., Maruti Swift, Hyundai Creta")

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(
                        value = labourText,
                        onValueChange = { labourText = it; error = null },
                        label = "Labour Charge (₹) *",
                        placeholder = "650",
                        enabled = !priceLocked,
                        helperText = if (priceLocked) "Requires price permission" else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("srv_price_input")
                    )
                    ModernTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = "Est. Duration (min) *",
                        placeholder = "60",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Tax Configuration (Garage-Driven)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("GST Applicable", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                    Switch(checked = taxApplicable, onCheckedChange = { taxApplicable = it })
                }
                if (taxApplicable) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Use Garage Default Tax Rate", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                            Text(
                                if (garageGstEnabled) "Garage config: ${garageGstRatePercent}%" else "Garage GST currently disabled (0%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                        Switch(checked = useGarageTaxDefault, onCheckedChange = { useGarageTaxDefault = it })
                    }
                    if (!useGarageTaxDefault) {
                        ModernTextField(
                            value = customTaxText,
                            onValueChange = { customTaxText = it },
                            label = "Custom Tax Rate (%)",
                            placeholder = "e.g., 18",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Inspection Checklist (Optional)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModernTextField(newCheckText, { newCheckText = it }, "Checklist Step", "e.g., Check drain plug torque", modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (newCheckText.isNotBlank()) {
                            checklistItems.add(newCheckText.trim())
                            newCheckText = ""
                        }
                    }) { Icon(Icons.Outlined.Add, contentDescription = "Add checklist item", tint = ElectricBlue) }
                }
                checklistItems.forEach { step ->
                    Row(Modifier.fillMaxWidth().background(ElectricBlueSoft.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy, modifier = Modifier.weight(1f))
                        IconButton(onClick = { checklistItems.remove(step) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove checklist item", tint = StatusError) }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Required Spare Parts (Optional)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                if (inventoryParts.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        inventoryParts.take(10).forEach { sp ->
                            SelectablePillChip(sp.partName, selectedPartId == sp.id, {
                                selectedPartId = sp.id; partNameInput = sp.partName; selectedPartSku = sp.sku
                            })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModernTextField(partNameInput, { partNameInput = it }, "Part Name", "e.g., Oil Filter", modifier = Modifier.weight(1.4f))
                    ModernTextField(partQtyInput, { partQtyInput = it.filter { ch -> ch.isDigit() } }, "Qty", "1", modifier = Modifier.weight(0.6f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    IconButton(onClick = {
                        if (partNameInput.isNotBlank()) {
                            requiredParts.add(
                                ServiceRequiredPart(
                                    partId = selectedPartId,
                                    partName = partNameInput.trim(),
                                    sku = selectedPartSku,
                                    quantity = (partQtyInput.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                                )
                            )
                            partNameInput = ""; partQtyInput = "1"; selectedPartId = ""; selectedPartSku = ""
                        }
                    }) { Icon(Icons.Outlined.Add, contentDescription = "Add required part", tint = ElectricBlue) }
                }
                requiredParts.forEach { rp ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${rp.partName} (x${rp.quantity})", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        IconButton(onClick = { requiredParts.remove(rp) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove part", tint = StatusError) }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Service Icon & Local Photo (Optional)", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SERVICE_ICON_KEYS.forEach { (key, label) ->
                        SelectablePillChip(label, iconKey == key, { iconKey = key })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(
                        text = if (imageLocalPath.isBlank()) "Attach Photo" else "Replace Photo",
                        leadingIcon = Icons.Outlined.AddAPhoto,
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    )
                    if (imageLocalPath.isNotBlank()) {
                        val bmp: Bitmap? = remember(imageLocalPath) { VehiclePhotoStorageHelper.loadLocalBitmap(imageLocalPath) }
                        if (bmp != null) {
                            Image(bmp.asImageBitmap(), contentDescription = "Service thumbnail", contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)))
                        }
                    }
                }
                if (imageLocalPath.isNotBlank()) {
                    Text("Stored locally on device (LOCAL_ONLY; Firebase Storage is not provisioned).", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active (visible for new Job Cards)", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                TextButton(
                    onClick = {
                        val charge = labourText.toDoubleOrNull() ?: 0.0
                        val dur = durationText.toLongOrNull() ?: 60L
                        when {
                            name.trim().length < 2 -> error = "Enter a valid service name."
                            code.trim().length < 2 -> error = "Enter a valid service code."
                            dupCode != null -> error = "Service code is already used."
                            charge < 0.0 -> error = "Labour charge cannot be negative."
                            else -> onSave(
                                name.trim(), code.trim(), selectedCatId, selectedCat?.name ?: "Other Services",
                                description.trim(), selectedVehicleTypes.toList(), makeModel.trim(), charge, dur,
                                taxApplicable, useGarageTaxDefault,
                                (customTaxText.toDoubleOrNull() ?: garageGstRatePercent).coerceIn(0.0, 100.0),
                                checklistItems.toList(), requiredParts.toList(), iconKey, imageLocalPath,
                                false, true
                            )
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Save Draft") }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (existing == null) "Save Service" else "Update",
                isLoading = isBusy,
                onClick = {
                    val charge = labourText.toDoubleOrNull()
                    val dur = durationText.toLongOrNull()
                    when {
                        name.trim().length < 2 -> error = "Enter a valid service name (min 2 chars)."
                        code.trim().length < 2 -> error = "Enter a valid service code (min 2 chars)."
                        dupCode != null -> error = "Service code already belongs to ${dupCode.name}."
                        charge == null || charge < 0.0 -> error = "Enter a valid non-negative labour charge."
                        dur == null || dur < 0L -> error = "Enter a valid estimated duration."
                        else -> onSave(
                            name.trim(), code.trim(), selectedCatId, selectedCat?.name ?: "Other Services",
                            description.trim(), selectedVehicleTypes.toList(), makeModel.trim(), charge, dur,
                            taxApplicable, useGarageTaxDefault,
                            (customTaxText.toDoubleOrNull() ?: garageGstRatePercent).coerceIn(0.0, 100.0),
                            checklistItems.toList(), requiredParts.toList(), iconKey, imageLocalPath,
                            active, false
                        )
                    }
                },
                modifier = Modifier.testTag("srv_save_btn")
            )
        }
    )
}
