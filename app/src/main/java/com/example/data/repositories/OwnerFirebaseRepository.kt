package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.CommunicationChannel
import com.example.data.models.CsvCustomerCandidate
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCommunicationLog
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreCustomerFollowUp
import com.example.data.models.FirestoreCustomerNote
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageExpense
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOwnerNotification
import com.example.data.models.FirestoreOwnerPreferences
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.DamageMarker
import com.example.data.models.FirestoreOdometerEntry
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.FirestoreVehicleInspection
import com.example.data.models.FirestoreVehicleReminder
import com.example.data.models.FollowUpCategory
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.JobCardStatus
import com.example.data.models.PhoneNormalizer
import com.example.data.models.ReminderType
import com.example.data.models.VehicleCheckInStatus
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.VehiclePlateNormalizer
import com.example.data.models.generateCheckInRef
import com.example.data.models.generateCustomerCode
import com.example.data.models.generateVehicleCode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OwnerFirebaseRepository(
    internal val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    internal fun requireUserId(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Please sign in with Google first.")

    internal fun <T> observeList(
        path: String,
        query: com.google.firebase.firestore.Query,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map(mapper)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    internal fun gRef(garageId: String) = db.collection("garages").document(garageId)

    fun observeBranches(garageId: String): Flow<List<FirestoreBranch>> =
        observeList("garages/$garageId/branches", gRef(garageId).collection("branches")) { snap ->
            snap.toObjects(FirestoreBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }
        }

    fun observeCustomers(garageId: String): Flow<List<FirestoreCustomer>> =
        observeList("garages/$garageId/customers", gRef(garageId).collection("customers")) { snap ->
            snap.toObjects(FirestoreCustomer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeVehicles(garageId: String): Flow<List<FirestoreVehicle>> =
        observeList("garages/$garageId/vehicles", gRef(garageId).collection("vehicles")) { snap ->
            snap.toObjects(FirestoreVehicle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeJobCards(garageId: String): Flow<List<FirestoreJobCard>> =
        observeList("garages/$garageId/jobCards", gRef(garageId).collection("jobCards")) { snap ->
            snap.toObjects(FirestoreJobCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
        }

    fun observeParts(garageId: String): Flow<List<FirestoreSparePart>> =
        observeList("garages/$garageId/parts", gRef(garageId).collection("parts")) { snap ->
            snap.toObjects(FirestoreSparePart::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.partName }
        }

    fun observeInvoices(garageId: String): Flow<List<FirestoreGarageInvoice>> =
        observeList("garages/$garageId/invoices", gRef(garageId).collection("invoices")) { snap ->
            snap.toObjects(FirestoreGarageInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeExpenses(garageId: String): Flow<List<FirestoreGarageExpense>> =
        observeList("garages/$garageId/expenses", gRef(garageId).collection("expenses")) { snap ->
            snap.toObjects(FirestoreGarageExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeNotifications(garageId: String): Flow<List<FirestoreOwnerNotification>> =
        observeList("garages/$garageId/notifications", gRef(garageId).collection("notifications")) { snap ->
            snap.toObjects(FirestoreOwnerNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observePreferences(garageId: String): Flow<FirestoreOwnerPreferences> = flow {
        val path = "garages/$garageId/preferences/ownerDashboard"
        emitAll(
            gRef(garageId).collection("preferences").document("ownerDashboard")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(FirestoreOwnerPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: FirestoreOwnerPreferences()
                    } else FirestoreOwnerPreferences()
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMySubscription(ownerUid: String): Flow<FirestoreSubscription?> = flow {
        val path = "subscriptions"
        emitAll(
            db.collection("subscriptions")
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAvailablePlans(): Flow<List<FirestoreSubscriptionPlan>> =
        observeList("subscriptionPlans", db.collection("subscriptionPlans")) { snap ->
            snap.toObjects(FirestoreSubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    internal suspend fun writeAuditAndCommit(
        garageId: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String,
        mutate: (com.google.firebase.firestore.WriteBatch, String) -> Unit
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            mutate(batch, uid)
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to action,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "summary" to summary.take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/$targetType/$targetId")
            Result.failure(e)
        }
    }

    suspend fun updateGarageProfile(garage: FirestoreGarage): Result<Unit> =
        writeAuditAndCommit(
            garageId = garage.id,
            action = "GARAGE_PROFILE_UPDATED",
            targetType = "GARAGE",
            targetId = garage.id,
            summary = "Updated profile for ${garage.garageName}"
        ) { batch, _ ->
            batch.update(
                gRef(garage.id),
                mapOf(
                    "garageName" to garage.garageName.trim().take(100),
                    "garageType" to garage.garageType,
                    "contactNumber" to garage.contactNumber.trim().take(20),
                    "address" to garage.address.trim().take(240),
                    "city" to garage.city.trim().take(80),
                    "state" to garage.state.trim().take(80),
                    "pinCode" to garage.pinCode.trim().take(12),
                    "email" to garage.email.trim().take(120),
                    "gstin" to garage.gstin.trim().uppercase().take(20),
                    "businessReg" to garage.businessReg.trim().take(60),
                    "workingDays" to garage.workingDays.trim().take(60),
                    "openingTime" to garage.openingTime.trim().take(12),
                    "closingTime" to garage.closingTime.trim().take(12),
                    "holidayNote" to garage.holidayNote.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

    suspend fun saveBranch(
        garageId: String,
        existingId: String?,
        name: String,
        code: String,
        address: String,
        city: String,
        contactNumber: String,
        active: Boolean,
        staffIds: List<String>,
        mechanicIds: List<String>
    ): Result<Unit> {
        val ref = if (existingId.isNullOrBlank()) gRef(garageId).collection("branches").document()
        else gRef(garageId).collection("branches").document(existingId)
        return writeAuditAndCommit(
            garageId, if (existingId.isNullOrBlank()) "BRANCH_CREATED" else "BRANCH_UPDATED",
            "BRANCH", ref.id, "${if (existingId.isNullOrBlank()) "Added" else "Updated"} branch $name"
        ) { batch, _ ->
            val data = mutableMapOf<String, Any>(
                "name" to name.trim().take(80),
                "code" to code.trim().uppercase().take(20),
                "address" to address.trim().take(200),
                "city" to city.trim().take(80),
                "contactNumber" to contactNumber.trim().take(20),
                "active" to active,
                "assignedStaffIds" to staffIds,
                "assignedMechanicIds" to mechanicIds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                data["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, data)
            } else batch.update(ref, data)
        }
    }

    suspend fun addCustomer(
        garageId: String,
        branchId: String,
        fullName: String,
        phone: String,
        email: String,
        address: String,
        notes: String
    ): Result<Unit> {
        val ref = gRef(garageId).collection("customers").document()
        val notifRef = gRef(garageId).collection("notifications").document()
        return writeAuditAndCommit(garageId, "CUSTOMER_CREATED", "CUSTOMER", ref.id, "Added customer $fullName") { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "fullName" to fullName.trim().take(80),
                    "phone" to phone.trim().take(20),
                    "email" to email.trim().take(120),
                    "address" to address.trim().take(200),
                    "notes" to notes.trim().take(300),
                    "branchId" to branchId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "title" to "New Customer Registered",
                    "message" to "$fullName ($phone) added to your garage.",
                    "category" to "CUSTOMER",
                    "read" to false,
                    "targetType" to "CUSTOMER",
                    "targetId" to ref.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun addVehicle(
        garageId: String,
        branchId: String,
        customerId: String,
        customerName: String,
        regNumber: String,
        makeModel: String,
        vehicleType: String,
        fuelType: String,
        year: String,
        odometer: Long
    ): Result<Unit> {
        val ref = gRef(garageId).collection("vehicles").document()
        val notifRef = gRef(garageId).collection("notifications").document()
        return writeAuditAndCommit(garageId, "VEHICLE_CREATED", "VEHICLE", ref.id, "Registered vehicle ${regNumber.uppercase()}") { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "customerId" to customerId,
                    "customerName" to customerName.trim().take(80),
                    "regNumber" to regNumber.trim().uppercase().take(30),
                    "makeModel" to makeModel.trim().take(80),
                    "vehicleType" to vehicleType,
                    "fuelType" to fuelType,
                    "year" to year.trim().take(6),
                    "odometer" to maxOf(0L, odometer),
                    "branchId" to branchId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "title" to "New Vehicle Entry",
                    "message" to "${regNumber.uppercase()} • $makeModel checked in.",
                    "category" to "VEHICLE",
                    "read" to false,
                    "targetType" to "VEHICLE",
                    "targetId" to ref.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun createJobCard(
        garageId: String,
        branchId: String,
        vehicleId: String,
        vehicleReg: String,
        customerId: String,
        customerName: String,
        mechanicId: String,
        mechanicName: String,
        complaint: String,
        labourAmount: Double,
        partsAmount: Double,
        dueDateMs: Long
    ): Result<Unit> {
        val ref = gRef(garageId).collection("jobCards").document()
        val notifRef = gRef(garageId).collection("notifications").document()
        val total = maxOf(0.0, labourAmount) + maxOf(0.0, partsAmount)
        return writeAuditAndCommit(garageId, "JOBCARD_CREATED", "JOBCARD", ref.id, "Created job card for $vehicleReg") { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "vehicleId" to vehicleId,
                    "vehicleReg" to vehicleReg.uppercase(),
                    "customerId" to customerId,
                    "customerName" to customerName,
                    "branchId" to branchId,
                    "assignedMechanicId" to mechanicId,
                    "assignedMechanicName" to mechanicName,
                    "status" to JobCardStatus.CHECKED_IN.name,
                    "complaint" to complaint.trim().take(400),
                    "labourAmount" to maxOf(0.0, labourAmount),
                    "partsAmount" to maxOf(0.0, partsAmount),
                    "estimatedTotal" to total,
                    "additionalWorkNote" to "",
                    "additionalWorkApproved" to false,
                    "dueDateMs" to dueDateMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "title" to "Job Card Opened",
                    "message" to "$vehicleReg assigned to ${mechanicName.ifBlank { "Unassigned" }}.",
                    "category" to "JOB_UPDATE",
                    "read" to false,
                    "targetType" to "JOBCARD",
                    "targetId" to ref.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun updateJobCardStatus(
        garageId: String,
        jobId: String,
        vehicleReg: String,
        newStatus: JobCardStatus,
        approveAdditionalWork: Boolean? = null
    ): Result<Unit> =
        writeAuditAndCommit(garageId, "JOBCARD_STATUS", "JOBCARD", jobId, "Updated $vehicleReg to ${newStatus.label}") { batch, _ ->
            val update = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approveAdditionalWork != null) update["additionalWorkApproved"] = approveAdditionalWork
            batch.update(gRef(garageId).collection("jobCards").document(jobId), update)
        }

    suspend fun saveSparePart(
        garageId: String,
        branchId: String,
        existingId: String?,
        partName: String,
        sku: String,
        category: String,
        quantity: Long,
        minStockThreshold: Long,
        unitCost: Double,
        sellingPrice: Double
    ): Result<Unit> {
        val ref = if (existingId.isNullOrBlank()) gRef(garageId).collection("parts").document()
        else gRef(garageId).collection("parts").document(existingId)
        return writeAuditAndCommit(
            garageId, "PART_UPDATED", "PART", ref.id,
            "${if (existingId.isNullOrBlank()) "Added" else "Updated"} part $partName (qty=$quantity)"
        ) { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "partName" to partName.trim().take(100),
                    "sku" to sku.trim().uppercase().take(40),
                    "category" to category.trim().take(40).ifBlank { "General" },
                    "quantity" to maxOf(0L, quantity),
                    "minStockThreshold" to maxOf(0L, minStockThreshold),
                    "unitCost" to maxOf(0.0, unitCost),
                    "sellingPrice" to maxOf(0.0, sellingPrice),
                    "branchId" to branchId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun createInvoice(
        garageId: String,
        branchId: String,
        jobCardId: String,
        customerId: String,
        customerName: String,
        vehicleReg: String,
        labourTotal: Double,
        partsTotal: Double,
        discount: Double,
        taxAmount: Double,
        collectedAmount: Double
    ): Result<Unit> {
        val ref = gRef(garageId).collection("invoices").document()
        val grandTotal = (maxOf(0.0, labourTotal) + maxOf(0.0, partsTotal) - maxOf(0.0, discount) + maxOf(0.0, taxAmount)).coerceAtLeast(0.0)
        val safeCollected = collectedAmount.coerceIn(0.0, grandTotal)
        val status = when {
            safeCollected >= grandTotal && grandTotal > 0.0 -> InvoicePaymentStatus.PAID
            safeCollected > 0.0 -> InvoicePaymentStatus.PARTIAL
            else -> InvoicePaymentStatus.UNPAID
        }
        return writeAuditAndCommit(garageId, "INVOICE_CREATED", "INVOICE", ref.id, "Created invoice for $vehicleReg ($grandTotal)") { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "jobCardId" to jobCardId,
                    "customerId" to customerId,
                    "customerName" to customerName,
                    "vehicleReg" to vehicleReg.uppercase(),
                    "branchId" to branchId,
                    "labourTotal" to maxOf(0.0, labourTotal),
                    "partsTotal" to maxOf(0.0, partsTotal),
                    "discount" to maxOf(0.0, discount),
                    "taxAmount" to maxOf(0.0, taxAmount),
                    "grandTotal" to grandTotal,
                    "collectedAmount" to safeCollected,
                    "paymentStatus" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun recordInvoicePayment(
        garageId: String,
        invoice: FirestoreGarageInvoice,
        additionalPayment: Double
    ): Result<Unit> {
        val newCollected = (invoice.collectedAmount + maxOf(0.0, additionalPayment)).coerceAtMost(invoice.grandTotal)
        val status = when {
            newCollected >= invoice.grandTotal -> InvoicePaymentStatus.PAID
            newCollected > 0.0 -> InvoicePaymentStatus.PARTIAL
            else -> InvoicePaymentStatus.UNPAID
        }
        return writeAuditAndCommit(
            garageId, "PAYMENT_RECORDED", "INVOICE", invoice.id,
            "Recorded payment on ${invoice.vehicleReg} (collected=$newCollected/${invoice.grandTotal})"
        ) { batch, _ ->
            batch.update(
                gRef(garageId).collection("invoices").document(invoice.id),
                mapOf(
                    "collectedAmount" to newCollected,
                    "paymentStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun recordExpense(
        garageId: String,
        branchId: String,
        category: String,
        description: String,
        amount: Double
    ): Result<Unit> {
        val ref = gRef(garageId).collection("expenses").document()
        return writeAuditAndCommit(garageId, "EXPENSE_RECORDED", "EXPENSE", ref.id, "Recorded expense $category ($amount)") { batch, _ ->
            batch.set(
                ref,
                mapOf(
                    "branchId" to branchId,
                    "category" to category.trim().take(40).ifBlank { "General" },
                    "description" to description.trim().take(200),
                    "amount" to maxOf(0.01, amount),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun markNotificationRead(garageId: String, notificationId: String): Result<Unit> =
        try {
            requireUserId()
            gRef(garageId).collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun markAllNotificationsRead(garageId: String, ids: List<String>): Result<Unit> =
        try {
            requireUserId()
            val batch = db.batch()
            ids.take(400).forEach { id ->
                batch.update(gRef(garageId).collection("notifications").document(id), mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun savePreferences(garageId: String, prefs: FirestoreOwnerPreferences): Result<Unit> =
        try {
            requireUserId()
            gRef(garageId).collection("preferences").document("ownerDashboard")
                .set(
                    mapOf(
                        "selectedBranchId" to prefs.selectedBranchId,
                        "dateRange" to prefs.dateRange,
                        "hiddenWidgets" to prefs.hiddenWidgets,
                        "widgetOrder" to prefs.widgetOrder,
                        "notificationsEnabled" to prefs.notificationsEnabled,
                        "gstEnabled" to prefs.gstEnabled,
                        "gstRatePercent" to prefs.gstRatePercent.coerceIn(0.0, 40.0),
                        "invoicePrefix" to prefs.invoicePrefix.trim().uppercase().take(12).ifBlank { "INV" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    // --- Prompt 06: Extended Centralized Customer Management ---

    fun observeCustomerNotes(garageId: String, customerId: String): Flow<List<FirestoreCustomerNote>> =
        observeList(
            "garages/$garageId/customers/$customerId/notes",
            gRef(garageId).collection("customers").document(customerId).collection("notes")
        ) { snap ->
            snap.toObjects(FirestoreCustomerNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeCustomerFollowUps(garageId: String, customerId: String): Flow<List<FirestoreCustomerFollowUp>> =
        observeList(
            "garages/$garageId/customers/$customerId/followUps",
            gRef(garageId).collection("customers").document(customerId).collection("followUps")
        ) { snap ->
            snap.toObjects(FirestoreCustomerFollowUp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<FirestoreCustomerFollowUp> { it.completed }.thenByDescending { it.dueDateMs })
        }

    fun observeCommunicationLogs(garageId: String, customerId: String): Flow<List<FirestoreCommunicationLog>> =
        observeList(
            "garages/$garageId/customers/$customerId/communicationLogs",
            gRef(garageId).collection("customers").document(customerId).collection("communicationLogs")
        ) { snap ->
            snap.toObjects(FirestoreCommunicationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun saveCustomerFull(
        garageId: String,
        existing: FirestoreCustomer?,
        branchId: String,
        fullName: String,
        phone: String,
        alternateMobile: String,
        email: String,
        address: String,
        city: String,
        state: String,
        pinCode: String,
        preferredContactMethod: String,
        whatsappConsent: Boolean,
        smsConsent: Boolean,
        marketingConsent: Boolean,
        notes: String,
        customLabels: List<String>,
        nextServiceDueMs: Long,
        createdByName: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val isNew = existing == null || existing.id.isBlank()
            val ref = if (isNew) gRef(garageId).collection("customers").document()
            else gRef(garageId).collection("customers").document(existing.id)
            val code = existing?.customerCode?.ifBlank { generateCustomerCode() } ?: generateCustomerCode()
            val normalized = PhoneNormalizer.normalize(phone)
            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "customerCode" to code,
                "garageId" to garageId,
                "fullName" to fullName.trim().take(80),
                "phone" to phone.trim().take(20),
                "normalizedMobile" to normalized,
                "alternateMobile" to alternateMobile.trim().take(20),
                "email" to email.trim().take(120),
                "address" to address.trim().take(200),
                "city" to city.trim().take(80),
                "state" to state.trim().take(80),
                "pinCode" to pinCode.trim().take(12),
                "preferredContactMethod" to preferredContactMethod,
                "whatsappConsent" to whatsappConsent,
                "smsConsent" to smsConsent,
                "marketingConsent" to marketingConsent,
                "notes" to notes.trim().take(500),
                "customerStatus" to (existing?.customerStatus?.ifBlank { "ACTIVE" } ?: "ACTIVE"),
                "customLabels" to customLabels.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(8),
                "nextServiceDueMs" to nextServiceDueMs,
                "branchId" to branchId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdBy"] = uid
                payload["createdByName"] = createdByName.trim().take(80)
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                batch.set(
                    gRef(garageId).collection("notifications").document(),
                    mapOf(
                        "title" to "New Customer Registered",
                        "message" to "$fullName ($phone) • $code",
                        "category" to "CUSTOMER",
                        "read" to false,
                        "targetType" to "CUSTOMER",
                        "targetId" to ref.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(ref, payload)
            }
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to if (isNew) "CUSTOMER_CREATED" else "CUSTOMER_UPDATED",
                    "targetType" to "CUSTOMER",
                    "targetId" to ref.id,
                    "summary" to "${if (isNew) "Registered" else "Updated"} customer $fullName ($code)".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/customers")
            Result.failure(e)
        }
    }

    suspend fun setCustomerArchived(
        garageId: String,
        customer: FirestoreCustomer,
        archived: Boolean
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = if (archived) "CUSTOMER_ARCHIVED" else "CUSTOMER_RESTORED",
        targetType = "CUSTOMER",
        targetId = customer.id,
        summary = "${if (archived) "Archived" else "Restored"} customer ${customer.fullName}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("customers").document(customer.id),
            mapOf(
                "customerStatus" to if (archived) "ARCHIVED" else "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun updateVehicleDetails(
        garageId: String,
        vehicleId: String,
        regNumber: String,
        makeModel: String,
        vehicleType: String,
        fuelType: String,
        year: String,
        odometer: Long
    ): Result<Unit> = writeAuditAndCommit(
        garageId, "VEHICLE_UPDATED", "VEHICLE", vehicleId, "Updated vehicle ${regNumber.uppercase()}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("vehicles").document(vehicleId),
            mapOf(
                "regNumber" to regNumber.trim().uppercase().take(30),
                "makeModel" to makeModel.trim().take(80),
                "vehicleType" to vehicleType,
                "fuelType" to fuelType,
                "year" to year.trim().take(6),
                "odometer" to maxOf(0L, odometer),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun batchImportCustomers(
        garageId: String,
        branchId: String,
        candidates: List<CsvCustomerCandidate>,
        createdByName: String
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            val valid = candidates.filter { it.error == null && !it.isDuplicate }
            if (valid.isEmpty()) return Result.success(0)

            valid.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { row ->
                    val ref = gRef(garageId).collection("customers").document()
                    batch.set(
                        ref,
                        mapOf(
                            "customerCode" to generateCustomerCode(),
                            "garageId" to garageId,
                            "fullName" to row.fullName.trim().take(80),
                            "phone" to row.phone.trim().take(20),
                            "normalizedMobile" to row.normalizedMobile,
                            "alternateMobile" to row.alternateMobile.trim().take(20),
                            "email" to row.email.trim().take(120),
                            "address" to row.address.trim().take(200),
                            "city" to row.city.trim().take(80),
                            "state" to row.state.trim().take(80),
                            "pinCode" to row.pinCode.trim().take(12),
                            "preferredContactMethod" to "PHONE",
                            "whatsappConsent" to false,
                            "smsConsent" to false,
                            "marketingConsent" to false,
                            "notes" to row.notes.trim().take(500),
                            "customerStatus" to "ACTIVE",
                            "customLabels" to emptyList<String>(),
                            "createdBy" to uid,
                            "createdByName" to createdByName.trim().take(80),
                            "nextServiceDueMs" to 0L,
                            "branchId" to branchId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    db.collection("auditLogs").document(),
                    mapOf(
                        "actorUid" to uid,
                        "garageId" to garageId,
                        "action" to "CUSTOMERS_IMPORTED",
                        "targetType" to "CUSTOMER",
                        "targetId" to "CSV_BATCH",
                        "summary" to "Imported ${chunk.size} customer(s) via CSV",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(valid.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/customers")
            Result.failure(e)
        }
    }

    suspend fun saveCustomerNote(
        garageId: String,
        customerId: String,
        existingId: String?,
        content: String,
        sensitive: Boolean,
        actorName: String
    ): Result<Unit> {
        val ref = if (existingId.isNullOrBlank()) {
            gRef(garageId).collection("customers").document(customerId).collection("notes").document()
        } else {
            gRef(garageId).collection("customers").document(customerId).collection("notes").document(existingId)
        }
        return writeAuditAndCommit(garageId, "CUSTOMER_NOTE_SAVED", "CUSTOMER", customerId, "Saved note for customer") { batch, uid ->
            val data = mutableMapOf<String, Any>(
                "content" to content.trim().take(1000),
                "sensitive" to sensitive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                data["createdByUid"] = uid
                data["createdByName"] = actorName.trim().take(80)
                data["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, data)
            } else {
                batch.update(ref, data)
            }
        }
    }

    suspend fun saveCustomerFollowUp(
        garageId: String,
        customerId: String,
        title: String,
        category: FollowUpCategory,
        dueDateMs: Long,
        notes: String,
        actorName: String
    ): Result<Unit> {
        val ref = gRef(garageId).collection("customers").document(customerId).collection("followUps").document()
        return writeAuditAndCommit(garageId, "FOLLOWUP_CREATED", "CUSTOMER", customerId, "Added ${category.label}: $title") { batch, uid ->
            batch.set(
                ref,
                mapOf(
                    "title" to title.trim().take(160),
                    "category" to category.name,
                    "dueDateMs" to dueDateMs,
                    "completed" to false,
                    "notes" to notes.trim().take(400),
                    "createdByUid" to uid,
                    "createdByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun setFollowUpCompleted(
        garageId: String,
        customerId: String,
        followUp: FirestoreCustomerFollowUp,
        completed: Boolean
    ): Result<Unit> = writeAuditAndCommit(
        garageId, "FOLLOWUP_UPDATED", "CUSTOMER", customerId,
        "Marked follow-up '${followUp.title}' as ${if (completed) "done" else "open"}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("customers").document(customerId).collection("followUps").document(followUp.id),
            mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
        )
    }

    suspend fun logCommunicationAttempt(
        garageId: String,
        customerId: String,
        channel: CommunicationChannel,
        templateType: String,
        preview: String,
        deliveryState: String,
        actorName: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            gRef(garageId).collection("customers").document(customerId).collection("communicationLogs")
                .add(
                    mapOf(
                        "channel" to channel.name,
                        "templateType" to templateType,
                        "preview" to preview.trim().take(300),
                        "deliveryState" to deliveryState,
                        "actorUid" to uid,
                        "actorName" to actorName.trim().take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Prompt 07: Smart Vehicle Management, Check-In, Inspection, Odometer & Reminders ---

    fun observeVehicleCheckIns(garageId: String): Flow<List<FirestoreVehicleCheckIn>> =
        observeList("garages/$garageId/vehicleCheckIns", gRef(garageId).collection("vehicleCheckIns")) { snap ->
            snap.toObjects(FirestoreVehicleCheckIn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.arrivalAtMs.takeIf { ms -> ms > 0L } ?: (it.createdAt?.toDate()?.time ?: 0L) }
        }

    fun observeVehicleInspections(garageId: String, vehicleId: String): Flow<List<FirestoreVehicleInspection>> =
        observeList(
            "garages/$garageId/vehicles/$vehicleId/vehicleInspections",
            gRef(garageId).collection("vehicles").document(vehicleId).collection("vehicleInspections")
        ) { snap ->
            snap.toObjects(FirestoreVehicleInspection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeVehicleOdometerHistory(garageId: String, vehicleId: String): Flow<List<FirestoreOdometerEntry>> =
        observeList(
            "garages/$garageId/vehicles/$vehicleId/vehicleOdometerHistory",
            gRef(garageId).collection("vehicles").document(vehicleId).collection("vehicleOdometerHistory")
        ) { snap ->
            snap.toObjects(FirestoreOdometerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeVehicleReminders(garageId: String, vehicleId: String): Flow<List<FirestoreVehicleReminder>> =
        observeList(
            "garages/$garageId/vehicles/$vehicleId/vehicleReminders",
            gRef(garageId).collection("vehicles").document(vehicleId).collection("vehicleReminders")
        ) { snap ->
            snap.toObjects(FirestoreVehicleReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<FirestoreVehicleReminder> { it.completed }.thenBy { it.dueDateMs })
        }

    suspend fun saveVehicleFull(
        garageId: String,
        existing: FirestoreVehicle?,
        branchId: String,
        customerId: String,
        customerName: String,
        regNumber: String,
        manufacturer: String,
        model: String,
        variant: String,
        vehicleType: String,
        fuelType: String,
        transmission: String,
        colour: String,
        year: String,
        engineNumber: String,
        chassisNumber: String,
        odometer: Long,
        photoReferences: List<VehiclePhotoReference>,
        nextServiceDateMs: Long,
        nextServiceOdometer: Long,
        insuranceExpiryMs: Long,
        pucExpiryMs: Long,
        actorName: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val isNew = existing == null || existing.id.isBlank()
            val ref = if (isNew) gRef(garageId).collection("vehicles").document()
            else gRef(garageId).collection("vehicles").document(existing.id)
            val normReg = VehiclePlateNormalizer.normalize(regNumber)
            val displayReg = VehiclePlateNormalizer.formatDisplay(regNumber).ifBlank { regNumber.trim().uppercase() }
            val makeModel = listOf(manufacturer.trim(), model.trim()).filter { it.isNotBlank() }.joinToString(" ").ifBlank {
                existing?.makeModel.orEmpty().ifBlank { "Vehicle" }
            }
            val code = existing?.vehicleCode?.ifBlank { generateVehicleCode() } ?: generateVehicleCode()
            val prevOdo = existing?.odometer ?: 0L
            val newOdo = maxOf(0L, odometer)

            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "vehicleCode" to code,
                "garageId" to garageId,
                "customerId" to customerId,
                "customerName" to customerName.trim().take(80),
                "regNumber" to displayReg.take(30),
                "normalizedRegistrationNumber" to normReg.take(24),
                "manufacturer" to manufacturer.trim().take(40),
                "model" to model.trim().take(40),
                "variant" to variant.trim().take(40),
                "makeModel" to makeModel.take(80),
                "vehicleType" to vehicleType,
                "fuelType" to fuelType,
                "transmission" to transmission,
                "colour" to colour.trim().take(30),
                "year" to year.trim().take(6),
                "engineNumber" to engineNumber.trim().uppercase().take(40),
                "chassisNumber" to chassisNumber.trim().uppercase().take(40),
                "odometer" to newOdo,
                "vehicleStatus" to (existing?.vehicleStatus?.ifBlank { "ACTIVE" } ?: "ACTIVE"),
                "photoReferences" to photoReferences.map { it.toFirestoreMap() },
                "nextServiceDateMs" to nextServiceDateMs,
                "nextServiceOdometer" to maxOf(0L, nextServiceOdometer),
                "insuranceExpiryMs" to insuranceExpiryMs,
                "pucExpiryMs" to pucExpiryMs,
                "branchId" to branchId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdBy"] = uid
                payload["createdByName"] = actorName.trim().take(80)
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                batch.set(
                    gRef(garageId).collection("notifications").document(),
                    mapOf(
                        "title" to "New Vehicle Registered",
                        "message" to "$displayReg • $makeModel ($code)",
                        "category" to "VEHICLE",
                        "read" to false,
                        "targetType" to "VEHICLE",
                        "targetId" to ref.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(ref, payload)
            }

            if (isNew && newOdo > 0L || (!isNew && newOdo != prevOdo)) {
                val odoRef = ref.collection("vehicleOdometerHistory").document()
                batch.set(
                    odoRef,
                    mapOf(
                        "vehicleId" to ref.id,
                        "readingKm" to newOdo,
                        "previousReadingKm" to prevOdo,
                        "deltaKm" to (newOdo - prevOdo),
                        "source" to if (isNew) "REGISTRATION" else "PROFILE_EDIT",
                        "isCorrection" to (!isNew && newOdo < prevOdo),
                        "lowerReadingWarningAccepted" to (!isNew && newOdo < prevOdo),
                        "note" to if (isNew) "Initial registration reading" else "Updated from vehicle profile",
                        "recordedByUid" to uid,
                        "recordedByName" to actorName.trim().take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to if (isNew) "VEHICLE_CREATED" else "VEHICLE_UPDATED",
                    "targetType" to "VEHICLE",
                    "targetId" to ref.id,
                    "summary" to "${if (isNew) "Registered" else "Updated"} vehicle $displayReg ($makeModel)".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/vehicles")
            Result.failure(e)
        }
    }

    suspend fun setVehicleArchived(
        garageId: String,
        vehicle: FirestoreVehicle,
        archived: Boolean
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = if (archived) "VEHICLE_ARCHIVED" else "VEHICLE_RESTORED",
        targetType = "VEHICLE",
        targetId = vehicle.id,
        summary = "${if (archived) "Archived" else "Restored"} vehicle ${vehicle.regNumber}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("vehicles").document(vehicle.id),
            mapOf(
                "vehicleStatus" to if (archived) "ARCHIVED" else "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun addVehiclePhotoReference(
        garageId: String,
        vehicle: FirestoreVehicle,
        photo: VehiclePhotoReference
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = "VEHICLE_PHOTO_ADDED",
        targetType = "VEHICLE",
        targetId = vehicle.id,
        summary = "Attached ${photo.category} photo to ${vehicle.regNumber}"
    ) { batch, _ ->
        val updated = (vehicle.parsedPhotoReferences + photo).map { it.toFirestoreMap() }
        batch.update(
            gRef(garageId).collection("vehicles").document(vehicle.id),
            mapOf(
                "photoReferences" to updated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun createVehicleCheckIn(
        garageId: String,
        branchId: String,
        vehicle: FirestoreVehicle,
        customerId: String,
        customerName: String,
        assignedStaffId: String,
        assignedStaffName: String,
        odometerReading: Long,
        lowerReadingConfirmed: Boolean,
        complaint: String,
        conditionSummary: String,
        customerConfirmed: Boolean,
        createJobCard: Boolean,
        inspectionExterior: String,
        inspectionScratches: String,
        inspectionDents: String,
        inspectionBrokenParts: String,
        inspectionTyres: String,
        inspectionWarningLights: String,
        inspectionFuelLevel: String,
        inspectionDamageNotes: String,
        inspectionChecklist: List<String>,
        inspectionMarkers: List<DamageMarker>,
        photos: List<VehiclePhotoReference>,
        actorName: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val checkInRef = gRef(garageId).collection("vehicleCheckIns").document()
            val checkInCode = generateCheckInRef()
            val vRef = gRef(garageId).collection("vehicles").document(vehicle.id)
            val arrivalMs = System.currentTimeMillis()
            val newOdo = maxOf(0L, odometerReading)
            val prevOdo = vehicle.odometer
            val batch = db.batch()

            var createdJobId = ""
            if (createJobCard) {
                val jobRef = gRef(garageId).collection("jobCards").document()
                createdJobId = jobRef.id
                batch.set(
                    jobRef,
                    mapOf(
                        "vehicleId" to vehicle.id,
                        "vehicleReg" to vehicle.regNumber,
                        "customerId" to customerId,
                        "customerName" to customerName,
                        "branchId" to branchId,
                        "assignedMechanicId" to assignedStaffId,
                        "assignedMechanicName" to assignedStaffName,
                        "status" to JobCardStatus.CHECKED_IN.name,
                        "complaint" to complaint.trim().take(400).ifBlank { "Routine check-in ($checkInCode)" },
                        "labourAmount" to 0.0,
                        "partsAmount" to 0.0,
                        "estimatedTotal" to 0.0,
                        "additionalWorkNote" to "",
                        "additionalWorkApproved" to false,
                        "dueDateMs" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val initialStatus = if (createJobCard) VehicleCheckInStatus.CHECKED_IN else VehicleCheckInStatus.JOB_CARD_PENDING
            batch.set(
                checkInRef,
                mapOf(
                    "checkInRef" to checkInCode,
                    "vehicleId" to vehicle.id,
                    "normalizedReg" to vehicle.effectiveNormalizedReg,
                    "vehicleReg" to vehicle.regNumber,
                    "customerId" to customerId,
                    "customerName" to customerName,
                    "branchId" to branchId,
                    "assignedStaffId" to assignedStaffId,
                    "assignedStaffName" to assignedStaffName,
                    "jobCardId" to createdJobId,
                    "odometerReading" to newOdo,
                    "complaint" to complaint.trim().take(400),
                    "conditionSummary" to conditionSummary.trim().take(240),
                    "status" to initialStatus.name,
                    "customerConfirmed" to customerConfirmed,
                    "photoReferences" to photos.map { it.toFirestoreMap() },
                    "arrivalAtMs" to arrivalMs,
                    "createdBy" to uid,
                    "createdByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Save immutable initial condition inspection alongside the check-in
            val insRef = vRef.collection("vehicleInspections").document()
            batch.set(
                insRef,
                mapOf(
                    "checkInId" to checkInRef.id,
                    "checkInRef" to checkInCode,
                    "vehicleId" to vehicle.id,
                    "vehicleReg" to vehicle.regNumber,
                    "exteriorCondition" to inspectionExterior.trim().take(40).ifBlank { "Good" },
                    "scratches" to inspectionScratches.trim().take(200),
                    "dents" to inspectionDents.trim().take(200),
                    "brokenParts" to inspectionBrokenParts.trim().take(200),
                    "tyreCondition" to inspectionTyres.trim().take(40).ifBlank { "Good" },
                    "warningLights" to inspectionWarningLights.trim().take(160),
                    "fuelLevel" to inspectionFuelLevel,
                    "odometerReading" to newOdo,
                    "damageNotes" to inspectionDamageNotes.trim().take(400),
                    "checklistPassed" to inspectionChecklist,
                    "damageMarkers" to inspectionMarkers.map { it.toFirestoreMap() },
                    "photoReferences" to photos.map { it.toFirestoreMap() },
                    "inspectedByUid" to uid,
                    "inspectedByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // Append odometer entry and update latest vehicle odometer
            val odoRef = vRef.collection("vehicleOdometerHistory").document()
            batch.set(
                odoRef,
                mapOf(
                    "vehicleId" to vehicle.id,
                    "readingKm" to newOdo,
                    "previousReadingKm" to prevOdo,
                    "deltaKm" to (newOdo - prevOdo),
                    "source" to "CHECK_IN",
                    "isCorrection" to (newOdo < prevOdo),
                    "lowerReadingWarningAccepted" to lowerReadingConfirmed,
                    "note" to "Recorded during check-in $checkInCode",
                    "recordedByUid" to uid,
                    "recordedByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                vRef,
                mapOf(
                    "odometer" to newOdo,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                gRef(garageId).collection("notifications").document(),
                mapOf(
                    "title" to "Vehicle Checked In",
                    "message" to "${vehicle.regNumber} ($checkInCode)${if (createJobCard) " + Job Card opened" else ""}",
                    "category" to "VEHICLE",
                    "read" to false,
                    "targetType" to "VEHICLE",
                    "targetId" to vehicle.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to "VEHICLE_CHECKED_IN",
                    "targetType" to "VEHICLE",
                    "targetId" to vehicle.id,
                    "summary" to "Check-in $checkInCode for ${vehicle.regNumber} at $newOdo km".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(checkInCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/vehicleCheckIns")
            Result.failure(e)
        }
    }

    suspend fun updateCheckInStatus(
        garageId: String,
        checkIn: FirestoreVehicleCheckIn,
        newStatus: VehicleCheckInStatus
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = "CHECKIN_STATUS",
        targetType = "CHECK_IN",
        targetId = checkIn.id,
        summary = "Updated ${checkIn.checkInRef} (${checkIn.vehicleReg}) to ${newStatus.label}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("vehicleCheckIns").document(checkIn.id),
            mapOf(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun saveVehicleInspection(
        garageId: String,
        vehicle: FirestoreVehicle,
        checkInId: String,
        checkInRef: String,
        exterior: String,
        scratches: String,
        dents: String,
        brokenParts: String,
        tyres: String,
        warningLights: String,
        fuelLevel: String,
        odometerReading: Long,
        damageNotes: String,
        checklistPassed: List<String>,
        markers: List<DamageMarker>,
        photos: List<VehiclePhotoReference>,
        actorName: String
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = "VEHICLE_INSPECTED",
        targetType = "VEHICLE",
        targetId = vehicle.id,
        summary = "Saved inspection for ${vehicle.regNumber} ($exterior)"
    ) { batch, uid ->
        val insRef = gRef(garageId).collection("vehicles").document(vehicle.id)
            .collection("vehicleInspections").document()
        batch.set(
            insRef,
            mapOf(
                "checkInId" to checkInId,
                "checkInRef" to checkInRef,
                "vehicleId" to vehicle.id,
                "vehicleReg" to vehicle.regNumber,
                "exteriorCondition" to exterior.trim().take(40).ifBlank { "Good" },
                "scratches" to scratches.trim().take(200),
                "dents" to dents.trim().take(200),
                "brokenParts" to brokenParts.trim().take(200),
                "tyreCondition" to tyres.trim().take(40).ifBlank { "Good" },
                "warningLights" to warningLights.trim().take(160),
                "fuelLevel" to fuelLevel,
                "odometerReading" to maxOf(0L, odometerReading),
                "damageNotes" to damageNotes.trim().take(400),
                "checklistPassed" to checklistPassed,
                "damageMarkers" to markers.map { it.toFirestoreMap() },
                "photoReferences" to photos.map { it.toFirestoreMap() },
                "inspectedByUid" to uid,
                "inspectedByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun recordOdometerReading(
        garageId: String,
        vehicle: FirestoreVehicle,
        newReadingKm: Long,
        isCorrection: Boolean,
        lowerWarningAccepted: Boolean,
        note: String,
        actorName: String
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = if (isCorrection) "ODOMETER_CORRECTED" else "ODOMETER_LOGGED",
        targetType = "VEHICLE",
        targetId = vehicle.id,
        summary = "Odometer for ${vehicle.regNumber}: ${vehicle.odometer} → $newReadingKm km"
    ) { batch, uid ->
        val safeReading = maxOf(0L, newReadingKm)
        val vRef = gRef(garageId).collection("vehicles").document(vehicle.id)
        batch.set(
            vRef.collection("vehicleOdometerHistory").document(),
            mapOf(
                "vehicleId" to vehicle.id,
                "readingKm" to safeReading,
                "previousReadingKm" to vehicle.odometer,
                "deltaKm" to (safeReading - vehicle.odometer),
                "source" to if (isCorrection) "MANUAL_CORRECTION" else "MANUAL_UPDATE",
                "isCorrection" to isCorrection,
                "lowerReadingWarningAccepted" to lowerWarningAccepted,
                "note" to note.trim().take(240),
                "recordedByUid" to uid,
                "recordedByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            vRef,
            mapOf("odometer" to safeReading, "updatedAt" to FieldValue.serverTimestamp())
        )
    }

    suspend fun saveVehicleReminder(
        garageId: String,
        vehicle: FirestoreVehicle,
        type: ReminderType,
        title: String,
        dueDateMs: Long,
        dueOdometerKm: Long,
        notes: String,
        actorName: String
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = "VEHICLE_REMINDER_SAVED",
        targetType = "VEHICLE",
        targetId = vehicle.id,
        summary = "Reminder '${type.label}' for ${vehicle.regNumber}: $title"
    ) { batch, uid ->
        val vRef = gRef(garageId).collection("vehicles").document(vehicle.id)
        batch.set(
            vRef.collection("vehicleReminders").document(),
            mapOf(
                "vehicleId" to vehicle.id,
                "vehicleReg" to vehicle.regNumber,
                "customerId" to vehicle.customerId,
                "customerName" to vehicle.customerName,
                "type" to type.name,
                "title" to title.trim().take(160),
                "dueDateMs" to dueDateMs,
                "dueOdometerKm" to maxOf(0L, dueOdometerKm),
                "notes" to notes.trim().take(300),
                "completed" to false,
                "createdByUid" to uid,
                "createdByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val expiryPatch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        when (type) {
            ReminderType.PERIODIC_SERVICE -> if (dueDateMs > 0L) expiryPatch["nextServiceDateMs"] = dueDateMs
            ReminderType.ODOMETER_SERVICE -> if (dueOdometerKm > 0L) expiryPatch["nextServiceOdometer"] = dueOdometerKm
            ReminderType.INSURANCE_EXPIRY -> if (dueDateMs > 0L) expiryPatch["insuranceExpiryMs"] = dueDateMs
            ReminderType.PUC_EXPIRY -> if (dueDateMs > 0L) expiryPatch["pucExpiryMs"] = dueDateMs
            ReminderType.OTHER -> Unit
        }
        if (expiryPatch.size > 1) batch.update(vRef, expiryPatch)
    }

    suspend fun setVehicleReminderCompleted(
        garageId: String,
        vehicleId: String,
        reminder: FirestoreVehicleReminder,
        completed: Boolean
    ): Result<Unit> = writeAuditAndCommit(
        garageId = garageId,
        action = "VEHICLE_REMINDER_UPDATED",
        targetType = "VEHICLE",
        targetId = vehicleId,
        summary = "Marked reminder '${reminder.title}' as ${if (completed) "done" else "open"}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("vehicles").document(vehicleId).collection("vehicleReminders").document(reminder.id),
            mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
        )
    }
}
