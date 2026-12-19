package com.example.features.customers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.CsvColumnMapping
import com.example.data.models.CsvCustomerCandidate
import com.example.data.models.CsvCustomerCodec
import com.example.data.models.FirestoreCustomer
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.SurfaceMuted

/**
 * Zero-permission Storage Access Framework (SAF) CSV Import & Export dialog.
 * Supports preview -> column mapping -> validation -> duplicate check -> review -> confirm -> summary.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerCsvDialog(
    existingCustomers: List<FirestoreCustomer>,
    canImport: Boolean,
    canExport: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmImport: (List<CsvCustomerCandidate>, onResult: (Int) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var headers by remember { mutableStateOf<List<String>>(emptyList()) }
    var rawRows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var mapping by remember { mutableStateOf(CsvColumnMapping()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var importSummary by remember { mutableStateOf<String?>(null) }

    val existingPhones = remember(existingCustomers) {
        existingCustomers.mapNotNull { it.effectiveNormalizedMobile.takeIf(String::isNotBlank) }.toSet()
    }

    val candidates = remember(rawRows, mapping, existingPhones) {
        if (rawRows.isEmpty()) emptyList()
        else CsvCustomerCodec.validateRows(rawRows, mapping, existingPhones)
    }
    val validCount = remember(candidates) { candidates.count { it.error == null && !it.isDuplicate } }
    val dupCount = remember(candidates) { candidates.count { it.isDuplicate } }
    val invalidCount = remember(candidates) { candidates.count { it.error != null } }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val (hdr, rows) = CsvCustomerCodec.parseCsv(content)
            if (hdr.isEmpty() || rows.isEmpty()) {
                errorMessage = "Selected CSV file has no data rows."
            } else {
                headers = hdr
                rawRows = rows
                mapping = CsvCustomerCodec.autoDetectMapping(hdr)
                errorMessage = null
                importSummary = null
                statusMessage = "Loaded ${rows.size} row(s). Review column mapping before importing."
            }
        }.onFailure {
            errorMessage = "Could not read selected CSV file: ${it.localizedMessage}"
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val csv = CsvCustomerCodec.exportCustomers(existingCustomers.filter { !it.archived })
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
            errorMessage = null
            statusMessage = "Exported ${existingCustomers.count { !it.archived }} active customer(s) to CSV."
        }.onFailure {
            errorMessage = "Could not write CSV export: ${it.localizedMessage}"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Import / Export Customers (CSV)", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Uses Android Storage Access Framework — no broad storage permissions required. Exports omit sensitive notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )

                if (canExport) {
                    SecondaryButton(
                        text = "Export Active Customers to CSV",
                        leadingIcon = Icons.Outlined.Download,
                        onClick = { exportLauncher.launch("garageflow_customers.csv") },
                        modifier = Modifier.fillMaxWidth().testTag("csv_export_button")
                    )
                }

                if (canImport) {
                    PrimaryButton(
                        text = "Select CSV File to Import",
                        leadingIcon = Icons.Outlined.UploadFile,
                        onClick = { importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                        modifier = Modifier.fillMaxWidth().testTag("csv_import_pick_button")
                    )
                }

                statusMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusSuccess) }
                errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusError) }

                importSummary?.let { summary ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SurfaceMuted).padding(10.dp)
                    ) {
                        Text("Import Summary", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }

                if (headers.isNotEmpty()) {
                    HorizontalDivider(color = HairlineBorder)
                    Text("Column Mapping", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                    ColumnPicker("Full Name *", headers, mapping.fullNameIndex) { mapping = mapping.copy(fullNameIndex = it) }
                    ColumnPicker("Mobile *", headers, mapping.phoneIndex) { mapping = mapping.copy(phoneIndex = it) }
                    ColumnPicker("Email", headers, mapping.emailIndex) { mapping = mapping.copy(emailIndex = it) }
                    ColumnPicker("City", headers, mapping.cityIndex) { mapping = mapping.copy(cityIndex = it) }

                    HorizontalDivider(color = HairlineBorder)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("$validCount Valid", BadgeTone.SUCCESS, showDot = false)
                        StatusBadge("$dupCount Duplicate", BadgeTone.WARNING, showDot = false)
                        StatusBadge("$invalidCount Invalid", BadgeTone.ERROR, showDot = false)
                    }

                    candidates.take(6).forEach { row ->
                        val color = when {
                            row.error != null -> StatusError
                            row.isDuplicate -> StatusWarning
                            else -> StatusSuccess
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SurfaceMuted).padding(8.dp)
                        ) {
                            Text("Row ${row.rowNumber}: ${row.fullName.ifBlank { "(missing)" }} • ${row.phone}", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                            val detail = row.error ?: if (row.isDuplicate) "Duplicate mobile detected — will skip" else "Ready to import"
                            Text(detail, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = color)
                        }
                    }
                    if (candidates.size > 6) {
                        Text("+ ${candidates.size - 6} more row(s) validated.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        },
        confirmButton = {
            if (canImport && validCount > 0 && importSummary == null) {
                PrimaryButton(
                    text = "Import $validCount Row(s)",
                    isLoading = isBusy,
                    onClick = {
                        onConfirmImport(candidates) { imported ->
                            importSummary = "Imported: $imported • Skipped duplicates: $dupCount • Invalid rows: $invalidCount"
                            headers = emptyList()
                            rawRows = emptyList()
                        }
                    },
                    modifier = Modifier.testTag("csv_confirm_import_button")
                )
            } else {
                Spacer(Modifier.height(1.dp))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnPicker(
    label: String,
    headers: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MainText)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectablePillChip("None", selectedIndex == -1, { onSelect(-1) })
            headers.forEachIndexed { idx, h ->
                SelectablePillChip(h, selectedIndex == idx, { onSelect(idx) })
            }
        }
    }
}
