package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreAttendance
import com.example.data.models.FirestoreEmployee
import com.example.data.models.FirestoreHelperTask
import com.example.data.models.FirestoreJobAssignment
import com.example.data.models.FirestoreWorkSession
import com.example.data.models.JobAssignmentStatus
import com.example.data.models.HelperTaskStatus
import com.example.data.models.WorkSessionStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.Locale

fun OwnerFirebaseRepository.observeEmployees(garageId: String): Flow<List<FirestoreEmployee>> =
    observeList(
        "garages/$garageId/employees",
        gRef(garageId).collection("employees")
    ) { snap ->
        snap.toObjects(FirestoreEmployee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<FirestoreEmployee> { it.blocked }.thenBy { it.fullName.lowercase(Locale.US) })
    }

fun OwnerFirebaseRepository.observeJobAssignments(garageId: String): Flow<List<FirestoreJobAssignment>> =
    observeList(
        "garages/$garageId/jobAssignments",
        gRef(garageId).collection("jobAssignments")
    ) { snap ->
        snap.toObjects(FirestoreJobAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeHelperTasks(garageId: String): Flow<List<FirestoreHelperTask>> =
    observeList(
        "garages/$garageId/helperTasks",
        gRef(garageId).collection("helperTasks")
    ) { snap ->
        snap.toObjects(FirestoreHelperTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeWorkSessions(garageId: String): Flow<List<FirestoreWorkSession>> =
    observeList(
        "garages/$garageId/workSessions",
        gRef(garageId).collection("workSessions")
    ) { snap ->
        snap.toObjects(FirestoreWorkSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.startedAtMs }
    }

fun OwnerFirebaseRepository.observeAttendance(garageId: String): Flow<List<FirestoreAttendance>> =
    observeList(
        "garages/$garageId/attendance",
        gRef(garageId).collection("attendance")
    ) { snap ->
        snap.toObjects(FirestoreAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.dateKey }
    }

suspend fun OwnerFirebaseRepository.saveEmployee(
    garageId: String,
    existingId: String?,
    fullName: String,
    photoUrl: String,
    mobile: String,
    email: String,
    employeeId: String,
    role: String,
    specialization: String,
    experienceYears: Double,
    skills: List<String>,
    joiningDateMs: Long,
    employmentType: String,
    basicSalary: Double,
    allowances: Double,
    assignedBranchId: String,
    active: Boolean,
    blocked: Boolean,
    availabilityStatus: String,
    emergencyContact: String,
    actorName: String
): Result<String> {
    val cleanName = fullName.trim().take(100)
    val cleanEmpId = employeeId.trim().uppercase(Locale.US)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Employee full name must be at least 2 characters."))
    if (cleanEmpId.length < 2) return Result.failure(IllegalArgumentException("Employee ID must be at least 2 characters."))
    if (mobile.trim().length < 10) return Result.failure(IllegalArgumentException("Enter a valid mobile number."))

    return try {
        val uid = requireUserId()
        val garageRef = gRef(garageId)
        val empRef = if (existingId.isNullOrBlank()) garageRef.collection("employees").document()
        else garageRef.collection("employees").document(existingId)

        val idKey = cleanEmpId.replace(Regex("[^A-Z0-9]"), "_")
        val indexRef = garageRef.collection("employeeIdIndex").document(idKey)

        db.runTransaction { tx ->
            val idxSnap = tx.get(indexRef)
            if (idxSnap.exists()) {
                val ownerEmpId = idxSnap.getString("employeeDocId").orEmpty()
                if (ownerEmpId.isNotBlank() && ownerEmpId != empRef.id) {
                    throw IllegalStateException("Employee ID '$cleanEmpId' is already registered in this garage.")
                }
            }
            tx.set(
                indexRef,
                mapOf(
                    "employeeDocId" to empRef.id,
                    "employeeId" to cleanEmpId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val payload = mutableMapOf<String, Any>(
                "garageId" to garageId,
                "fullName" to cleanName,
                "photoUrl" to photoUrl,
                "mobile" to mobile.trim().take(20),
                "email" to email.trim().take(100),
                "employeeId" to cleanEmpId,
                "normalizedEmployeeId" to idKey,
                "role" to role,
                "specialization" to specialization,
                "experienceYears" to experienceYears.coerceAtLeast(0.0),
                "skills" to skills.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct(),
                "joiningDateMs" to if (joiningDateMs > 0L) joiningDateMs else System.currentTimeMillis(),
                "employmentType" to employmentType,
                "basicSalary" to basicSalary.coerceAtLeast(0.0),
                "allowances" to allowances.coerceAtLeast(0.0),
                "assignedBranchId" to assignedBranchId,
                "active" to active,
                "blocked" to blocked,
                "availabilityStatus" to availabilityStatus,
                "emergencyContact" to emergencyContact.trim().take(100),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingId.isNullOrBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                tx.set(empRef, payload)
            } else {
                tx.update(empRef, payload)
            }

            tx.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to if (existingId.isNullOrBlank()) "EMPLOYEE_CREATED" else "EMPLOYEE_UPDATED",
                    "targetType" to "EMPLOYEE",
                    "targetId" to empRef.id,
                    "summary" to "${if (existingId.isNullOrBlank()) "Created" else "Updated"} employee '$cleanName' ($cleanEmpId, $role)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            empRef.id
        }.await().let { Result.success(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e !is IllegalStateException) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/employees")
        }
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.setEmployeeBlocked(
    garageId: String,
    employeeId: String,
    blocked: Boolean,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = if (blocked) "EMPLOYEE_BLOCKED" else "EMPLOYEE_UNBLOCKED",
    targetType = "EMPLOYEE",
    targetId = employeeId,
    summary = "${if (blocked) "Blocked" else "Unblocked"} employee ID $employeeId"
) { batch, uid ->
    batch.update(
        gRef(garageId).collection("employees").document(employeeId),
        mapOf(
            "blocked" to blocked,
            "active" to !blocked,
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.assignJobCardToMechanics(
    garageId: String,
    jobCardId: String,
    jobCardNumber: String,
    mechanicIds: List<String>,
    mechanicNames: List<String>,
    helperIds: List<String>,
    helperNames: List<String>,
    priority: String,
    expectedCompletionMs: Long,
    actorName: String
): Result<String> {
    if (mechanicIds.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one mechanic for assignment."))
    return writeAuditAndCommit(
        garageId = garageId,
        action = "JOB_ASSIGNED",
        targetType = "JOBCARD",
        targetId = jobCardId,
        summary = "Assigned job $jobCardNumber to ${mechanicNames.joinToString(", ")}"
    ) { batch, uid ->
        val assignmentRef = gRef(garageId).collection("jobAssignments").document()
        val assignmentMap = mapOf(
            "garageId" to garageId,
            "jobCardId" to jobCardId,
            "jobCardNumber" to jobCardNumber,
            "mechanicIds" to mechanicIds,
            "mechanicNames" to mechanicNames,
            "helperIds" to helperIds,
            "helperNames" to helperNames,
            "priority" to priority,
            "expectedCompletionMs" to expectedCompletionMs,
            "assignedByUid" to uid,
            "assignedByName" to actorName.trim(),
            "status" to JobAssignmentStatus.ASSIGNED.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(assignmentRef, assignmentMap)

        // Also update JobCard document assignment fields
        batch.update(
            gRef(garageId).collection("jobCards").document(jobCardId),
            mapOf(
                "assignedMechanicIds" to mechanicIds,
                "assignedHelperIds" to helperIds,
                "priority" to priority,
                "expectedCompletionMs" to expectedCompletionMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }.map { "Assigned successfully" }
}

suspend fun OwnerFirebaseRepository.saveHelperTask(
    garageId: String,
    taskId: String?,
    jobCardId: String,
    jobCardNumber: String,
    title: String,
    description: String,
    taskType: String,
    assignedHelperId: String,
    assignedHelperName: String,
    priority: String,
    dueDateMs: Long,
    actorName: String
): Result<String> {
    if (title.trim().length < 3) return Result.failure(IllegalArgumentException("Task title must be at least 3 characters."))
    if (assignedHelperId.isBlank()) return Result.failure(IllegalArgumentException("Assign task to a helper."))

    val ref = if (taskId.isNullOrBlank()) gRef(garageId).collection("helperTasks").document()
    else gRef(garageId).collection("helperTasks").document(taskId)

    val res = writeAuditAndCommit(
        garageId = garageId,
        action = if (taskId.isNullOrBlank()) "HELPER_TASK_CREATED" else "HELPER_TASK_UPDATED",
        targetType = "HELPER_TASK",
        targetId = ref.id,
        summary = "${if (taskId.isNullOrBlank()) "Created" else "Updated"} helper task '$title' for $assignedHelperName"
    ) { batch, uid ->
        val payload = mutableMapOf<String, Any>(
            "garageId" to garageId,
            "jobCardId" to jobCardId,
            "jobCardNumber" to jobCardNumber,
            "title" to title.trim().take(120),
            "description" to description.trim().take(300),
            "taskType" to taskType,
            "assignedHelperId" to assignedHelperId,
            "assignedHelperName" to assignedHelperName,
            "assignedByUid" to uid,
            "assignedByName" to actorName.trim(),
            "priority" to priority,
            "dueDateMs" to dueDateMs,
            "status" to HelperTaskStatus.PENDING.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (taskId.isNullOrBlank()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            batch.set(ref, payload)
        } else {
            batch.update(ref, payload)
        }
    }
    return res.map { ref.id }
}

suspend fun OwnerFirebaseRepository.updateHelperTaskStatus(
    garageId: String,
    taskId: String,
    newStatus: HelperTaskStatus,
    notes: String,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "HELPER_TASK_STATUS_UPDATED",
    targetType = "HELPER_TASK",
    targetId = taskId,
    summary = "Updated helper task status to ${newStatus.label}"
) { batch, _ ->
    val payload = mutableMapOf<String, Any>(
        "status" to newStatus.name,
        "completionNotes" to notes.trim().take(250),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (newStatus == HelperTaskStatus.COMPLETED) {
        payload["completedAt"] = FieldValue.serverTimestamp()
    }
    batch.update(gRef(garageId).collection("helperTasks").document(taskId), payload)
}

suspend fun OwnerFirebaseRepository.recordAttendance(
    garageId: String,
    employeeId: String,
    employeeName: String,
    employeeRole: String,
    dateKey: String,
    checkInMs: Long,
    checkOutMs: Long,
    status: String,
    notes: String
): Result<Unit> {
    val docId = "${employeeId}_$dateKey"
    val ref = gRef(garageId).collection("attendance").document(docId)
    return writeAuditAndCommit(
        garageId = garageId,
        action = "ATTENDANCE_RECORDED",
        targetType = "ATTENDANCE",
        targetId = docId,
        summary = "Attendance recorded for $employeeName on $dateKey: $status"
    ) { batch, uid ->
        val payload = mapOf(
            "garageId" to garageId,
            "employeeId" to employeeId,
            "employeeName" to employeeName,
            "employeeRole" to employeeRole,
            "dateKey" to dateKey,
            "checkInMs" to checkInMs,
            "checkOutMs" to checkOutMs,
            "status" to status,
            "notes" to notes.trim().take(150),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(ref, payload)
    }
}
