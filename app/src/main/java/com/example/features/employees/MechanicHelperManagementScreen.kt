package com.example.features.employees

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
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
import com.example.data.models.EmployeeRole
import com.example.data.models.FirestoreAttendance
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreEmployee
import com.example.data.models.FirestoreHelperTask
import com.example.data.models.FirestoreJobAssignment
import com.example.data.models.FirestoreJobCard
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun MechanicHelperManagementScreen(
    garageId: String,
    employees: List<FirestoreEmployee>,
    assignments: List<FirestoreJobAssignment>,
    helperTasks: List<FirestoreHelperTask>,
    attendanceRecords: List<FirestoreAttendance>,
    jobCards: List<FirestoreJobCard>,
    branches: List<FirestoreBranch>,
    canManageEmployees: Boolean,
    canManageSalary: Boolean,
    bottomPadding: Dp,
    onSaveEmployee: (
        existingId: String?,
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
    ) -> Unit,
    onAssignJob: (jobCardId: String, jobCardNumber: String, mechanicIds: List<String>, mechanicNames: List<String>, helperIds: List<String>, helperNames: List<String>, priority: String, expectedCompletionMs: Long) -> Unit,
    onSaveHelperTask: (taskId: String?, jobCardId: String, jobCardNumber: String, title: String, description: String, taskType: String, assignedHelperId: String, assignedHelperName: String, priority: String, dueDateMs: Long) -> Unit,
    onRecordAttendance: (employeeId: String, employeeName: String, role: String, dateKey: String, checkIn: Long, status: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Mechanics, 1=Helpers, 2=Assignments, 3=Tasks, 4=Attendance, 5=Performance
    var query by remember { mutableStateOf("") }
    var showAddEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<FirestoreEmployee?>(null) }
    var employeeDialogRole by remember { mutableStateOf(EmployeeRole.MECHANIC) }

    val mechanics = remember(employees) { employees.filter { it.role == EmployeeRole.MECHANIC.name } }
    val helpers = remember(employees) { employees.filter { it.role == EmployeeRole.HELPER.name } }

    val filteredMechanics = remember(mechanics, query) {
        if (query.isBlank()) mechanics else mechanics.filter { it.fullName.contains(query, true) || it.employeeId.contains(query, true) || it.specialization.contains(query, true) }
    }
    val filteredHelpers = remember(helpers, query) {
        if (query.isBlank()) helpers else helpers.filter { it.fullName.contains(query, true) || it.employeeId.contains(query, true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Mechanics (${mechanics.size})", "Helpers (${helpers.size})", "Assignments (${assignments.size})", "Tasks (${helperTasks.size})", "Attendance", "Performance").forEachIndexed { idx, label ->
                SelectablePillChip(label, selectedTab == idx, { selectedTab = idx })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            when (selectedTab) {
                0 -> {
                    if (canManageEmployees) {
                        item(key = "add_mch") {
                            PrimaryButton(
                                text = "Add Mechanic",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = { editingEmployee = null; employeeDialogRole = EmployeeRole.MECHANIC; showAddEmployeeDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item(key = "mch_search") {
                        ModernTextField(query, { query = it }, "Search Mechanics", "Name, ID, Specialization", leadingIcon = Icons.Outlined.Search)
                    }
                    if (filteredMechanics.isEmpty()) {
                        item(key = "mch_empty") {
                            EmptyState("No Mechanics Found", "Add qualified mechanics for bay repairs, diagnostics, and electrical work.")
                        }
                    } else {
                        items(filteredMechanics, key = { it.id }) { mch ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(mch.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text("${mch.employeeId} • ${mch.parsedSpecialization.label} • ${mch.experienceYears}y exp", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    StatusBadge(
                                        label = if (mch.blocked) "Blocked" else mch.parsedAvailability.label,
                                        tone = if (mch.blocked) BadgeTone.ERROR else BadgeTone.SUCCESS,
                                        showDot = false
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Mobile: ${mch.mobile} • Skills: ${mch.skills.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                if (canManageEmployees) {
                                    Spacer(Modifier.height(8.dp))
                                    SecondaryButton(text = "Edit Profile", onClick = { editingEmployee = mch; employeeDialogRole = EmployeeRole.MECHANIC; showAddEmployeeDialog = true })
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (canManageEmployees) {
                        item(key = "add_hlp") {
                            PrimaryButton(
                                text = "Add Helper",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = { editingEmployee = null; employeeDialogRole = EmployeeRole.HELPER; showAddEmployeeDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item(key = "hlp_search") {
                        ModernTextField(query, { query = it }, "Search Helpers", "Name, ID", leadingIcon = Icons.Outlined.Search)
                    }
                    if (filteredHelpers.isEmpty()) {
                        item(key = "hlp_empty") {
                            EmptyState("No Helpers Found", "Helpers assist mechanics, handle vehicle prep, and collect tools.")
                        }
                    } else {
                        items(filteredHelpers, key = { it.id }) { hlp ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(hlp.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text("${hlp.employeeId} • Support & Workshop Prep", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    StatusBadge(hlp.parsedAvailability.label, BadgeTone.INFO, showDot = false)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Mobile: ${hlp.mobile}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                if (canManageEmployees) {
                                    Spacer(Modifier.height(8.dp))
                                    SecondaryButton(text = "Edit Profile", onClick = { editingEmployee = hlp; employeeDialogRole = EmployeeRole.HELPER; showAddEmployeeDialog = true })
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item(key = "asg_hdr") {
                        Text("Job Assignments (${assignments.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    }
                    if (assignments.isEmpty()) {
                        item(key = "asg_empty") {
                            EmptyState("No Job Assignments Yet", "Assign job cards to mechanics to track bay repair progress.")
                        }
                    } else {
                        items(assignments, key = { it.id }) { asg ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Job: ${asg.jobCardNumber}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    StatusBadge(asg.parsedStatus.label, BadgeTone.SUCCESS, showDot = false)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Assigned Mechanics: ${asg.mechanicNames.joinToString(", ").ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                                Text("Helpers: ${asg.helperNames.joinToString(", ").ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                Text("Priority: ${asg.priority}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            }
                        }
                    }
                }
                3 -> {
                    item(key = "tsk_hdr") {
                        Text("Helper Tasks (${helperTasks.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    }
                    if (helperTasks.isEmpty()) {
                        item(key = "tsk_empty") {
                            EmptyState("No Helper Tasks", "Assign specific tasks (parts pickup, vehicle cleaning, tool return) to helpers.")
                        }
                    } else {
                        items(helperTasks, key = { it.id }) { tsk ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tsk.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    StatusBadge(tsk.parsedStatus.label, BadgeTone.INFO, showDot = false)
                                }
                                Text("Helper: ${tsk.assignedHelperName} • Job: ${tsk.jobCardNumber}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                if (tsk.description.isNotBlank()) {
                                    Text(tsk.description, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item(key = "att_hdr") {
                        Text("Attendance Records (${attendanceRecords.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    }
                    if (attendanceRecords.isEmpty()) {
                        item(key = "att_empty") {
                            EmptyState("No Attendance Logged", "Daily check-in, check-out, and break tracking for mechanics and helpers.")
                        }
                    } else {
                        items(attendanceRecords, key = { it.id }) { att ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(att.employeeName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    StatusBadge(att.status, BadgeTone.SUCCESS, showDot = false)
                                }
                                Text("Date: ${att.dateKey} • Role: ${att.employeeRole}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }
                }
                5 -> {
                    item(key = "perf_card") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Text("Mechanic & Helper Performance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Spacer(Modifier.height(8.dp))
                            Text("Total Active Mechanics: ${mechanics.size}", style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy)
                            Text("Total Active Helpers: ${helpers.size}", style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy)
                            Text("Completed Job Assignments: ${assignments.count { it.status == "COMPLETED" }}", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                            Text("Completed Helper Tasks: ${helperTasks.count { it.status == "COMPLETED" }}", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                        }
                    }
                }
            }
        }
    }

    if (showAddEmployeeDialog) {
        AddEditEmployeeDialog(
            existing = editingEmployee,
            branches = branches,
            defaultRole = employeeDialogRole,
            canManageSalary = canManageSalary,
            isBusy = false,
            onDismiss = { showAddEmployeeDialog = false },
            onSave = { name, mob, mail, empId, r, spec, exp, skills, empType, sal, allow, branchId, active, emg ->
                onSaveEmployee(
                    editingEmployee?.id,
                    name,
                    mob,
                    mail,
                    empId,
                    r,
                    spec,
                    exp,
                    skills,
                    empType,
                    sal,
                    allow,
                    branchId,
                    active,
                    emg
                )
                showAddEmployeeDialog = false
            }
        )
    }
}
