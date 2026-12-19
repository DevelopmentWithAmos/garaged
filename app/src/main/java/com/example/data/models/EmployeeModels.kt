package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import java.util.UUID

enum class EmployeeRole(val label: String) {
    MECHANIC("Mechanic"),
    HELPER("Helper"),
    STAFF("Staff"),
    OWNER("Owner");

    companion object {
        fun safeParse(raw: String?): EmployeeRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: MECHANIC
    }
}

enum class EmploymentType(val label: String) {
    FULL_TIME("Full Time"),
    PART_TIME("Part Time"),
    CONTRACT("Contract");

    companion object {
        fun safeParse(raw: String?): EmploymentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: FULL_TIME
    }
}

enum class MechanicSpecialization(val label: String) {
    CAR_MECHANIC("Car Mechanic"),
    BIKE_MECHANIC("Bike Mechanic"),
    ENGINE_SPECIALIST("Engine Specialist"),
    AUTO_ELECTRICIAN("Auto Electrician"),
    AC_TECHNICIAN("AC Technician"),
    BRAKE_SPECIALIST("Brake Specialist"),
    SUSPENSION_SPECIALIST("Suspension Specialist"),
    DENTING_PAINTING("Denting and Painting"),
    GENERAL_TECHNICIAN("General Technician"),
    CUSTOM("Custom Specialization");

    companion object {
        fun safeParse(raw: String?): MechanicSpecialization =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: GENERAL_TECHNICIAN
    }
}

enum class EmployeeAvailability(val label: String) {
    AVAILABLE("Available"),
    BUSY("Busy"),
    ON_BREAK("On Break"),
    OFF_DUTY("Off Duty");

    companion object {
        fun safeParse(raw: String?): EmployeeAvailability =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: AVAILABLE
    }
}

enum class JobAssignmentStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    IN_PROGRESS("In Progress"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeParse(raw: String?): JobAssignmentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: PENDING
    }
}

enum class HelperTaskStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    IN_PROGRESS("In Progress"),
    ON_HOLD("On Hold"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeParse(raw: String?): HelperTaskStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: PENDING
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    ON_LEAVE("On Leave"),
    HALF_DAY("Half Day");

    companion object {
        fun safeParse(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: PRESENT
    }
}

enum class WorkSessionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed");

    companion object {
        fun safeParse(raw: String?): WorkSessionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreEmployee(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val mobile: String = "",
    val email: String = "",
    val employeeId: String = "",
    val normalizedEmployeeId: String = "",
    val role: String = EmployeeRole.MECHANIC.name,
    val specialization: String = MechanicSpecialization.GENERAL_TECHNICIAN.name,
    val experienceYears: Double = 0.0,
    val skills: List<String> = emptyList(),
    val joiningDateMs: Long = System.currentTimeMillis(),
    val employmentType: String = EmploymentType.FULL_TIME.name,
    val basicSalary: Double = 0.0,
    val allowances: Double = 0.0,
    val assignedBranchId: String = "",
    val active: Boolean = true,
    val blocked: Boolean = false,
    val availabilityStatus: String = EmployeeAvailability.AVAILABLE.name,
    val emergencyContact: String = "",
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: EmployeeRole
        get() = EmployeeRole.safeParse(role)

    val parsedSpecialization: MechanicSpecialization
        get() = MechanicSpecialization.safeParse(specialization)

    val parsedAvailability: EmployeeAvailability
        get() = EmployeeAvailability.safeParse(availabilityStatus)

    val effectiveNormalizedId: String
        get() = normalizedEmployeeId.ifBlank { employeeId.trim().uppercase(Locale.US) }
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobAssignment(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val jobCardId: String = "",
    val jobCardNumber: String = "",
    val mechanicIds: List<String> = emptyList(),
    val mechanicNames: List<String> = emptyList(),
    val helperIds: List<String> = emptyList(),
    val helperNames: List<String> = emptyList(),
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH, URGENT
    val expectedCompletionMs: Long = 0L,
    val assignedByUid: String = "",
    val assignedByName: String = "",
    val status: String = JobAssignmentStatus.PENDING.name,
    val reassignmentReason: String = "",
    val workDurationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: JobAssignmentStatus
        get() = JobAssignmentStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreHelperTask(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val jobCardId: String = "",
    val jobCardNumber: String = "",
    val title: String = "",
    val description: String = "",
    val taskType: String = "ASSIST_MECHANIC",
    val assignedHelperId: String = "",
    val assignedHelperName: String = "",
    val assignedByUid: String = "",
    val assignedByName: String = "",
    val priority: String = "MEDIUM",
    val dueDateMs: Long = 0L,
    val status: String = HelperTaskStatus.PENDING.name,
    val completionNotes: String = "",
    val photoUrls: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: HelperTaskStatus
        get() = HelperTaskStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreWorkSession(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val jobCardId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val employeeRole: String = EmployeeRole.MECHANIC.name,
    val status: String = WorkSessionStatus.ACTIVE.name,
    val startedAtMs: Long = System.currentTimeMillis(),
    val pausedAtMs: Long = 0L,
    val totalActiveDurationMs: Long = 0L,
    val pauseReason: String = "",
    val auditModifiedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: WorkSessionStatus
        get() = WorkSessionStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreAttendance(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val employeeRole: String = EmployeeRole.MECHANIC.name,
    val dateKey: String = "", // e.g. "2025-05-18"
    val checkInMs: Long = 0L,
    val checkOutMs: Long = 0L,
    val breakStartMs: Long = 0L,
    val breakEndMs: Long = 0L,
    val lateArrival: Boolean = false,
    val status: String = AttendanceStatus.PRESENT.name,
    val notes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus
        get() = AttendanceStatus.safeParse(status)
}
