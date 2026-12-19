package com.example.features.employees

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.data.models.EmployeeAvailability
import com.example.data.models.EmployeeRole
import com.example.data.models.EmploymentType
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreEmployee
import com.example.data.models.MechanicSpecialization
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditEmployeeDialog(
    existing: FirestoreEmployee?,
    branches: List<FirestoreBranch>,
    defaultRole: EmployeeRole,
    canManageSalary: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        mobile: String,
        email: String,
        employeeId: String,
        role: String,
        specialization: String,
        experienceYears: Double,
        skills: List<String>,
        employmentType: String,
        basicSalary: Double,
        allowances: Double,
        assignedBranchId: String,
        active: Boolean,
        emergencyContact: String
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var mobile by remember { mutableStateOf(existing?.mobile.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var employeeId by remember { mutableStateOf(existing?.employeeId ?: "EMP-101") }
    var role by remember { mutableStateOf(existing?.role ?: defaultRole.name) }
    var specialization by remember { mutableStateOf(existing?.specialization ?: MechanicSpecialization.GENERAL_TECHNICIAN.name) }
    var expText by remember { mutableStateOf(existing?.experienceYears?.toString() ?: "2.0") }
    var skillsText by remember { mutableStateOf(existing?.skills?.joinToString(", ") ?: "General Repair, Diagnostics") }
    var employmentType by remember { mutableStateOf(existing?.employmentType ?: EmploymentType.FULL_TIME.name) }
    var salaryText by remember { mutableStateOf(existing?.basicSalary?.toString() ?: "25000") }
    var allowanceText by remember { mutableStateOf(existing?.allowances?.toString() ?: "2000") }
    var branchId by remember { mutableStateOf(existing?.assignedBranchId ?: branches.firstOrNull()?.id.orEmpty()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var emergencyContact by remember { mutableStateOf(existing?.emergencyContact.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (existing == null) "Add ${defaultRole.displayName}" else "Edit ${defaultRole.displayName} • ${existing.employeeId}",
                color = PrimaryNavy,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(fullName, { fullName = it; error = null }, "Full Name *", "e.g., Rajesh Kumar")
                ModernTextField(employeeId, { employeeId = it.uppercase() }, "Employee ID *", "e.g., MCH-01 or HLP-01")
                ModernTextField(mobile, { mobile = it }, "Mobile Number *", "e.g., 9876543210", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                ModernTextField(email, { email = it }, "Email (Optional)", "e.g., rajesh@garage.com", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))

                Text("Role", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EmployeeRole.MECHANIC, EmployeeRole.HELPER, EmployeeRole.STAFF).forEach { r ->
                        SelectablePillChip(r.label, role == r.name, { role = r.name })
                    }
                }

                if (role == EmployeeRole.MECHANIC.name) {
                    Text("Specialization", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MechanicSpecialization.entries.forEach { spec ->
                            SelectablePillChip(spec.label, specialization == spec.name, { specialization = spec.name })
                        }
                    }
                    ModernTextField(expText, { expText = it }, "Experience (Years)", "e.g., 5.0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }

                ModernTextField(skillsText, { skillsText = it }, "Skills (Comma separated)", "e.g., Engine Tuning, Wiring, Brakes")
                ModernTextField(emergencyContact, { emergencyContact = it }, "Emergency Contact", "Name & Phone number")

                HorizontalDivider(color = HairlineBorder)
                Text("Employment & Salary", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmploymentType.entries.forEach { et ->
                        SelectablePillChip(et.label, employmentType == et.name, { employmentType = et.name })
                    }
                }

                if (canManageSalary) {
                    ModernTextField(salaryText, { salaryText = it }, "Basic Monthly Salary (₹)", "25000", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    ModernTextField(allowanceText, { allowanceText = it }, "Allowances (₹)", "2000", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                } else {
                    Text("Salary configuration is restricted to Garage Owners.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }

                if (branches.isNotEmpty()) {
                    Text("Assigned Branch", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        branches.forEach { br ->
                            SelectablePillChip(br.branchName, branchId == br.id, { branchId = br.id })
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active Status", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = if (existing == null) "Add Employee" else "Save Changes",
                isLoading = isBusy,
                onClick = {
                    if (fullName.trim().length < 2) error = "Enter full name."
                    else if (employeeId.trim().length < 2) error = "Enter employee ID."
                    else if (mobile.trim().length < 10) error = "Enter valid mobile."
                    else {
                        val skillsList = skillsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        onSave(
                            fullName.trim(),
                            mobile.trim(),
                            email.trim(),
                            employeeId.trim().uppercase(),
                            role,
                            specialization,
                            expText.toDoubleOrNull() ?: 0.0,
                            skillsList,
                            employmentType,
                            salaryText.toDoubleOrNull() ?: 0.0,
                            allowanceText.toDoubleOrNull() ?: 0.0,
                            branchId,
                            active,
                            emergencyContact.trim()
                        )
                    }
                }
            )
        }
    )
}
