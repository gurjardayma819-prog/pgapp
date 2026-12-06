package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AccountStatus
import com.example.data.model.AdminLog
import com.example.data.model.Complaint
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintStatus
import com.example.data.model.FeeNotification
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.FoodMenuDay
import com.example.data.model.LeaveApprovalStatus
import com.example.data.model.LeaveRequest
import com.example.data.model.NotificationType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PgAnnouncement
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.utils.CryptoUtils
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PgRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun currentUserEmail(): String =
        (auth.currentUser?.email ?: "").trim().lowercase()

    private fun <T> safeCollectionFlow(
        path: String,
        expectedUid: String,
        source: () -> Flow<List<T>>
    ): Flow<List<T>> = flow {
        emitAll(
            source().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    // --- ADMIN REAL-TIME STREAMS ---
    fun observeAllUsers(adminUid: String): Flow<List<UserAccount>> =
        safeCollectionFlow("users", adminUid) {
            db.collection("users").snapshots().map { snapshot ->
                snapshot.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
        }

    fun observeAllTenants(adminUid: String): Flow<List<PgTenant>> =
        safeCollectionFlow("tenants", adminUid) {
            db.collection("tenants").snapshots().map { snapshot ->
                snapshot.toObjects(PgTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.roomNumber }
            }
        }

    fun observeAllFeeRecords(adminUid: String): Flow<List<FeeRecord>> =
        safeCollectionFlow("fee_records", adminUid) {
            db.collection("fee_records").snapshots().map { snapshot ->
                snapshot.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
        }

    fun observeAllComplaints(adminUid: String): Flow<List<Complaint>> =
        safeCollectionFlow("complaints", adminUid) {
            db.collection("complaints").snapshots().map { snapshot ->
                snapshot.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

    fun observeAllLeaveRequests(adminUid: String): Flow<List<LeaveRequest>> =
        safeCollectionFlow("leave_requests", adminUid) {
            db.collection("leave_requests").snapshots().map { snapshot ->
                snapshot.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

    fun observeAdminLogs(adminUid: String): Flow<List<AdminLog>> =
        safeCollectionFlow("admin_logs", adminUid) {
            db.collection("admin_logs").snapshots().map { snapshot ->
                snapshot.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

    // --- SHARED (SIGNED-IN) STREAMS ---
    fun observeFoodMenu(uid: String): Flow<List<FoodMenuDay>> =
        safeCollectionFlow("food_menu", uid) {
            db.collection("food_menu").snapshots().map { snapshot ->
                snapshot.toObjects(FoodMenuDay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeAnnouncements(uid: String): Flow<List<PgAnnouncement>> =
        safeCollectionFlow("pg_announcements", uid) {
            db.collection("pg_announcements").snapshots().map { snapshot ->
                snapshot.toObjects(PgAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

    fun observePgSettings(uid: String): Flow<PgSettings> = flow {
        emitAll(
            db.collection("pg_settings").document("config").snapshots()
                .map { snapshot ->
                    snapshot.toObject(PgSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PgSettings(id = "config")
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, "pg_settings/config")
                    }
                    throw error
                }
        )
    }

    // --- STUDENT SCOPED STREAMS ---
    fun observeStudentTenants(uid: String, email: String): Flow<List<PgTenant>> =
        safeCollectionFlow("tenants", uid) {
            db.collection("tenants")
                .whereEqualTo("studentEmail", email.trim().lowercase())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PgTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    fun observeStudentFeeRecords(uid: String, email: String): Flow<List<FeeRecord>> =
        safeCollectionFlow("fee_records", uid) {
            db.collection("fee_records")
                .whereEqualTo("studentEmail", email.trim().lowercase())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.billingMonth }
                }
        }

    fun observeStudentNotifications(uid: String, email: String): Flow<List<FeeNotification>> =
        safeCollectionFlow("notifications", uid) {
            db.collection("notifications")
                .whereEqualTo("studentEmail", email.trim().lowercase())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FeeNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observeStudentComplaints(uid: String, email: String): Flow<List<Complaint>> =
        safeCollectionFlow("complaints", uid) {
            db.collection("complaints")
                .whereEqualTo("studentEmail", email.trim().lowercase())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observeStudentLeaveRequests(uid: String, email: String): Flow<List<LeaveRequest>> =
        safeCollectionFlow("leave_requests", uid) {
            db.collection("leave_requests")
                .whereEqualTo("studentEmail", email.trim().lowercase())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    private suspend fun logAdminAction(action: String, summary: String) {
        val uid = auth.currentUser?.uid ?: return
        val email = currentUserEmail().ifBlank { "admin@pg.app" }
        try {
            db.collection("admin_logs").document().set(
                mapOf(
                    "adminUid" to uid,
                    "adminEmail" to email,
                    "action" to action.take(80),
                    "targetSummary" to summary.take(250),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking audit log
        }
    }

    // --- STUDENT PROFILE / KYC ---
    suspend fun registerOrUpdateStudentKyc(
        existingTenant: PgTenant?,
        studentName: String,
        fatherName: String,
        motherName: String,
        phone: String,
        parentPhone: String,
        permanentAddress: String,
        homeCityState: String,
        instituteOrCompany: String,
        rawAadhaar: String,
        aadhaarPhotoUri: String,
        passportPhotoUri: String,
        emergencyContact: String,
        preferredRoom: String,
        joiningDate: String,
        defaultRent: Long,
        defaultEntryFee: Long
    ): Result<Unit> {
        var docPath = "tenants"
        return try {
            val uid = requireUserId()
            val email = currentUserEmail()
            val cleanName = studentName.trim().take(80)
            require(cleanName.length >= 2) { "Full name is required" }
            require(email.contains("@")) { "Verified Google email required" }

            val (encryptedAadhaar, last4) = if (rawAadhaar.filter(Char::isDigit).length >= 4) {
                CryptoUtils.encryptAadhaar(rawAadhaar)
            } else {
                (existingTenant?.aadhaarEncrypted ?: "") to (existingTenant?.aadhaarLast4 ?: "")
            }

            if (existingTenant == null) {
                val docRef = db.collection("tenants").document("stu_$uid")
                docPath = docRef.path
                val today = joiningDate.ifBlank {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                docRef.set(
                    mapOf(
                        "studentName" to cleanName,
                        "studentEmail" to email,
                        "studentUid" to uid,
                        "fatherName" to fatherName.trim().take(80),
                        "motherName" to motherName.trim().take(80),
                        "phone" to phone.trim().take(20),
                        "parentPhone" to parentPhone.trim().take(20),
                        "permanentAddress" to permanentAddress.trim().take(250),
                        "homeCityState" to homeCityState.trim().take(100),
                        "instituteOrCompany" to instituteOrCompany.trim().take(120),
                        "aadhaarEncrypted" to encryptedAadhaar.take(512),
                        "aadhaarLast4" to last4.take(8),
                        "aadhaarPhotoUri" to aadhaarPhotoUri.take(350),
                        "passportPhotoUri" to passportPhotoUri.take(350),
                        "emergencyContact" to emergencyContact.trim().take(80),
                        "roomNumber" to preferredRoom.trim().ifBlank { "TBD" }.take(20),
                        "bedLabel" to "Pending Allotment",
                        "joiningDate" to today.take(20),
                        "monthlyRent" to defaultRent.coerceIn(0L, 500000L),
                        "entryFee" to defaultEntryFee.coerceIn(0L, 500000L),
                        "entryFeePaid" to false,
                        "dueDayOfMonth" to 5L,
                        "residenceStatus" to ResidenceStatus.ACTIVE.name,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = db.collection("tenants").document(existingTenant.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "studentName" to cleanName,
                        "studentUid" to uid,
                        "fatherName" to fatherName.trim().take(80),
                        "motherName" to motherName.trim().take(80),
                        "phone" to phone.trim().take(20),
                        "parentPhone" to parentPhone.trim().take(20),
                        "permanentAddress" to permanentAddress.trim().take(250),
                        "homeCityState" to homeCityState.trim().take(100),
                        "instituteOrCompany" to instituteOrCompany.trim().take(120),
                        "aadhaarEncrypted" to encryptedAadhaar.take(512),
                        "aadhaarLast4" to last4.take(8),
                        "aadhaarPhotoUri" to aadhaarPhotoUri.take(350),
                        "passportPhotoUri" to passportPhotoUri.take(350),
                        "emergencyContact" to emergencyContact.trim().take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- STUDENT COMPLAINTS, LEAVE REQUESTS & ONLINE UPI REF ---
    suspend fun submitComplaint(
        tenant: PgTenant,
        category: ComplaintCategory,
        description: String,
        photoUri: String
    ): Result<Unit> {
        var docPath = "complaints"
        return try {
            val uid = requireUserId()
            val cleanDesc = description.trim().take(500)
            require(cleanDesc.length >= 3) { "Please describe your issue (min 3 characters)" }
            val ref = db.collection("complaints").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "tenantId" to tenant.id,
                    "studentName" to tenant.studentName,
                    "studentEmail" to tenant.studentEmail,
                    "studentUid" to uid,
                    "roomNumber" to tenant.roomNumber,
                    "category" to category.name,
                    "description" to cleanDesc,
                    "photoUri" to photoUri.take(350),
                    "complaintStatus" to ComplaintStatus.PENDING.name,
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitLeaveRequest(
        tenant: PgTenant,
        fromDate: String,
        toDate: String,
        reason: String
    ): Result<Unit> {
        var docPath = "leave_requests"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().take(300)
            require(cleanReason.length >= 3) { "Please provide a reason for leave/outing" }
            val ref = db.collection("leave_requests").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "tenantId" to tenant.id,
                    "studentName" to tenant.studentName,
                    "studentEmail" to tenant.studentEmail,
                    "studentUid" to uid,
                    "roomNumber" to tenant.roomNumber,
                    "fromDate" to fromDate.trim().take(20),
                    "toDate" to toDate.trim().take(20),
                    "reason" to cleanReason,
                    "approvalStatus" to LeaveApprovalStatus.PENDING.name,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitStudentPaymentRef(
        recordId: String,
        method: PaymentMethod,
        transactionRef: String,
        notes: String
    ): Result<Unit> {
        val docPath = "fee_records/$recordId"
        return try {
            requireUserId()
            require(transactionRef.trim().isNotEmpty()) { "Enter UPI / Transaction Reference ID" }
            db.collection("fee_records").document(recordId).update(
                mapOf(
                    "paymentMethod" to method.name,
                    "transactionRef" to transactionRef.trim().take(80),
                    "notes" to notes.trim().ifBlank { "Submitted by student for verification" }.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val docPath = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createAutoMonthlyNotificationIfNeeded(
        tenant: PgTenant,
        billingMonth: String,
        title: String,
        message: String,
        type: NotificationType,
        amountDue: Long
    ): Result<Boolean> {
        val safeMonth = billingMonth.replace("-", "_")
        val docId = "auto_${tenant.id}_${safeMonth}_${type.name}"
        val docPath = "notifications/$docId"
        return try {
            val uid = requireUserId()
            val email = currentUserEmail().ifBlank { tenant.studentEmail.trim().lowercase() }
            val existingDocs = db.collection("notifications")
                .whereEqualTo("studentEmail", email)
                .get()
                .await()
            if (existingDocs.documents.any { it.id == docId }) {
                return Result.success(false)
            }
            val docRef = db.collection("notifications").document(docId)
            docRef.set(
                mapOf(
                    "tenantId" to tenant.id,
                    "studentEmail" to email,
                    "studentUid" to uid,
                    "title" to title.trim().take(100),
                    "message" to message.trim().take(400),
                    "notificationType" to type.name,
                    "billingMonth" to billingMonth.trim().take(20),
                    "amountDue" to amountDue.coerceIn(0L, 500000L),
                    "readFlag" to false,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN MUTATIONS ---
    suspend fun updateUserRoleAndStatus(
        user: UserAccount,
        newRole: UserRole,
        newStatus: AccountStatus
    ): Result<Unit> {
        val docPath = "users/${user.userId}"
        return try {
            val adminUid = requireUserId()
            db.collection("users").document(user.userId).update(
                mapOf(
                    "role" to newRole.name,
                    "accountStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val adminRef = db.collection("admins").document(user.userId)
            if (newRole == UserRole.ADMIN) {
                adminRef.set(
                    mapOf(
                        "adminUid" to user.userId,
                        "email" to user.email.trim().lowercase(),
                        "displayName" to user.displayName.take(80).ifBlank { "Admin" },
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                adminRef.delete().await()
            }
            logAdminAction("USER_ACCESS_UPDATE", "${user.email} -> ${newRole.name} / ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTenantByAdmin(
        existingTenant: PgTenant?,
        studentName: String,
        studentEmail: String,
        fatherName: String,
        motherName: String,
        phone: String,
        parentPhone: String,
        permanentAddress: String,
        homeCityState: String,
        instituteOrCompany: String,
        rawAadhaar: String,
        emergencyContact: String,
        roomNumber: String,
        bedLabel: String,
        joiningDate: String,
        monthlyRent: Long,
        entryFee: Long,
        entryFeePaid: Boolean,
        dueDayOfMonth: Long,
        residenceStatus: ResidenceStatus
    ): Result<Unit> {
        var docPath = "tenants"
        return try {
            val adminUid = requireUserId()
            val cleanName = studentName.trim().take(80)
            val cleanEmail = studentEmail.trim().lowercase().take(120)
            val cleanRoom = roomNumber.trim().take(20)
            require(cleanName.length >= 2) { "Student name must be at least 2 characters" }
            require(cleanEmail.contains("@")) { "Valid student email required" }
            require(cleanRoom.isNotEmpty()) { "Room number is required" }

            val (encAadhaar, last4) = if (rawAadhaar.filter(Char::isDigit).length >= 4) {
                CryptoUtils.encryptAadhaar(rawAadhaar)
            } else {
                (existingTenant?.aadhaarEncrypted ?: "") to (existingTenant?.aadhaarLast4 ?: "")
            }

            if (existingTenant == null) {
                val tenantRef = db.collection("tenants").document()
                docPath = tenantRef.path
                val today = joiningDate.ifBlank {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                tenantRef.set(
                    mapOf(
                        "studentName" to cleanName,
                        "studentEmail" to cleanEmail,
                        "studentUid" to "",
                        "fatherName" to fatherName.trim().take(80),
                        "motherName" to motherName.trim().take(80),
                        "phone" to phone.trim().take(20),
                        "parentPhone" to parentPhone.trim().take(20),
                        "permanentAddress" to permanentAddress.trim().take(250),
                        "homeCityState" to homeCityState.trim().take(100),
                        "instituteOrCompany" to instituteOrCompany.trim().take(120),
                        "aadhaarEncrypted" to encAadhaar.take(512),
                        "aadhaarLast4" to last4.take(8),
                        "aadhaarPhotoUri" to "",
                        "passportPhotoUri" to "",
                        "emergencyContact" to emergencyContact.trim().take(80),
                        "roomNumber" to cleanRoom,
                        "bedLabel" to bedLabel.trim().take(20),
                        "joiningDate" to today.take(20),
                        "monthlyRent" to monthlyRent.coerceIn(0L, 500000L),
                        "entryFee" to entryFee.coerceIn(0L, 500000L),
                        "entryFeePaid" to entryFeePaid,
                        "dueDayOfMonth" to dueDayOfMonth.coerceIn(1L, 28L),
                        "residenceStatus" to residenceStatus.name,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (entryFee > 0L) {
                    db.collection("fee_records").document("entry_${tenantRef.id}").set(
                        mapOf(
                            "tenantId" to tenantRef.id,
                            "studentName" to cleanName,
                            "studentEmail" to cleanEmail,
                            "studentUid" to "",
                            "roomNumber" to cleanRoom,
                            "feeType" to FeeType.ENTRY_FEE.name,
                            "billingMonth" to "ADMISSION",
                            "dueDate" to today.take(20),
                            "amountDue" to entryFee,
                            "amountPaid" to if (entryFeePaid) entryFee else 0L,
                            "paymentStatus" to if (entryFeePaid) PaymentStatus.PAID.name else PaymentStatus.PENDING.name,
                            "paymentMethod" to if (entryFeePaid) PaymentMethod.CASH.name else PaymentMethod.NONE.name,
                            "transactionRef" to "",
                            "notes" to "PG admission entry fee",
                            "recordedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                logAdminAction("ADD_STUDENT", "$cleanName • Room $cleanRoom")
            } else {
                val tenantRef = db.collection("tenants").document(existingTenant.id)
                docPath = tenantRef.path
                tenantRef.update(
                    mapOf(
                        "studentName" to cleanName,
                        "studentEmail" to cleanEmail,
                        "fatherName" to fatherName.trim().take(80),
                        "motherName" to motherName.trim().take(80),
                        "phone" to phone.trim().take(20),
                        "parentPhone" to parentPhone.trim().take(20),
                        "permanentAddress" to permanentAddress.trim().take(250),
                        "homeCityState" to homeCityState.trim().take(100),
                        "instituteOrCompany" to instituteOrCompany.trim().take(120),
                        "aadhaarEncrypted" to encAadhaar.take(512),
                        "aadhaarLast4" to last4.take(8),
                        "emergencyContact" to emergencyContact.trim().take(80),
                        "roomNumber" to cleanRoom,
                        "bedLabel" to bedLabel.trim().take(20),
                        "joiningDate" to joiningDate.trim().take(20),
                        "monthlyRent" to monthlyRent.coerceIn(0L, 500000L),
                        "entryFee" to entryFee.coerceIn(0L, 500000L),
                        "entryFeePaid" to entryFeePaid,
                        "dueDayOfMonth" to dueDayOfMonth.coerceIn(1L, 28L),
                        "residenceStatus" to residenceStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logAdminAction("UPDATE_STUDENT", "$cleanName • Room $cleanRoom (${residenceStatus.name})")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTenant(tenant: PgTenant): Result<Unit> {
        val docPath = "tenants/${tenant.id}"
        return try {
            requireUserId()
            db.collection("tenants").document(tenant.id).delete().await()
            logAdminAction("DELETE_STUDENT", "${tenant.studentName} (${tenant.roomNumber})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordFeePayment(
        existingRecordId: String?,
        tenant: PgTenant,
        feeType: FeeType,
        billingMonth: String,
        amountDue: Long,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        notes: String
    ): Result<Unit> {
        var docPath = "fee_records"
        return try {
            val adminUid = requireUserId()
            val safeDue = amountDue.coerceIn(0L, 500000L)
            val safePaid = amountPaid.coerceIn(0L, 500000L)
            val status = when {
                safePaid >= safeDue && safeDue > 0L -> PaymentStatus.PAID
                safePaid > 0L -> PaymentStatus.PARTIAL
                else -> PaymentStatus.PENDING
            }
            val safeMethod = if (safePaid == 0L) PaymentMethod.NONE else paymentMethod
            val docId = existingRecordId?.takeIf { it.isNotBlank() }
                ?: if (feeType == FeeType.ENTRY_FEE) "entry_${tenant.id}"
                else "rent_${tenant.id}_${billingMonth.replace("-", "_")}"

            val docRef = db.collection("fee_records").document(docId)
            docPath = docRef.path
            val dueDateStr = if (feeType == FeeType.ENTRY_FEE) "ADMISSION" else "$billingMonth-${tenant.dueDayOfMonth.toString().padStart(2, '0')}"

            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to tenant.studentName,
                        "studentEmail" to tenant.studentEmail,
                        "roomNumber" to tenant.roomNumber,
                        "amountDue" to safeDue,
                        "amountPaid" to safePaid,
                        "paymentStatus" to status.name,
                        "paymentMethod" to safeMethod.name,
                        "transactionRef" to transactionRef.trim().take(80),
                        "notes" to notes.trim().take(200),
                        "recordedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "tenantId" to tenant.id,
                        "studentName" to tenant.studentName,
                        "studentEmail" to tenant.studentEmail,
                        "studentUid" to tenant.studentUid,
                        "roomNumber" to tenant.roomNumber,
                        "feeType" to feeType.name,
                        "billingMonth" to billingMonth.trim().take(20),
                        "dueDate" to dueDateStr.take(20),
                        "amountDue" to safeDue,
                        "amountPaid" to safePaid,
                        "paymentStatus" to status.name,
                        "paymentMethod" to safeMethod.name,
                        "transactionRef" to transactionRef.trim().take(80),
                        "notes" to notes.trim().take(200),
                        "recordedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (feeType == FeeType.ENTRY_FEE) {
                db.collection("tenants").document(tenant.id).update(
                    mapOf("entryFeePaid" to (status == PaymentStatus.PAID), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            logAdminAction("RECORD_PAYMENT", "${tenant.studentName}: ₹$safePaid ($billingMonth ${safeMethod.name})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun generateMonthlyRentBatch(
        tenants: List<PgTenant>,
        existingRecords: List<FeeRecord>,
        billingMonth: String
    ): Result<Int> {
        return try {
            val adminUid = requireUserId()
            var notified = 0
            val active = tenants.filter { it.parsedStatus() != ResidenceStatus.VACATED }
            val existingByTenant = existingRecords
                .filter { it.parsedFeeType() == FeeType.MONTHLY_RENT && it.billingMonth == billingMonth }
                .associateBy { it.tenantId }

            for (tenant in active) {
                val existing = existingByTenant[tenant.id]
                val dueDateStr = "$billingMonth-${tenant.dueDayOfMonth.toString().padStart(2, '0')}"
                if (existing == null && tenant.monthlyRent > 0L) {
                    val rentId = "rent_${tenant.id}_${billingMonth.replace("-", "_")}"
                    db.collection("fee_records").document(rentId).set(
                        mapOf(
                            "tenantId" to tenant.id,
                            "studentName" to tenant.studentName,
                            "studentEmail" to tenant.studentEmail,
                            "studentUid" to tenant.studentUid,
                            "roomNumber" to tenant.roomNumber,
                            "feeType" to FeeType.MONTHLY_RENT.name,
                            "billingMonth" to billingMonth,
                            "dueDate" to dueDateStr,
                            "amountDue" to tenant.monthlyRent,
                            "amountPaid" to 0L,
                            "paymentStatus" to PaymentStatus.PENDING.name,
                            "paymentMethod" to PaymentMethod.NONE.name,
                            "transactionRef" to "",
                            "notes" to "Monthly PG fees ($billingMonth)",
                            "recordedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val balance = existing?.balanceRemaining ?: tenant.monthlyRent
                if (balance > 0L) {
                    val notifId = "admin_${tenant.id}_${billingMonth.replace("-", "_")}_rent"
                    db.collection("notifications").document(notifId).set(
                        mapOf(
                            "tenantId" to tenant.id,
                            "studentEmail" to tenant.studentEmail,
                            "studentUid" to tenant.studentUid,
                            "title" to "PG Fees Reminder ($billingMonth)",
                            "message" to "Dear ${tenant.studentName}, your monthly PG fee of ₹$balance for Room ${tenant.roomNumber} is due on day ${tenant.dueDayOfMonth}.",
                            "notificationType" to NotificationType.MONTHLY_RENT.name,
                            "billingMonth" to billingMonth,
                            "amountDue" to balance,
                            "readFlag" to false,
                            "createdBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    notified++
                }
            }
            logAdminAction("MONTHLY_FEE_BATCH", "Generated $billingMonth invoices & sent $notified reminders")
            Result.success(notified)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "fee_records")
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastOrTargetedNotice(
        title: String,
        message: String,
        type: NotificationType,
        selectedTenants: List<PgTenant>?,
        billingMonth: String
    ): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            if (selectedTenants == null) {
                db.collection("pg_announcements").document().set(
                    mapOf(
                        "title" to title.trim().take(100),
                        "message" to message.trim().take(500),
                        "noticeType" to (if (type in listOf(NotificationType.HOLIDAY, NotificationType.FOOD_MENU, NotificationType.EVENT, NotificationType.RULES)) type.name else NotificationType.GENERAL.name),
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logAdminAction("SEND_ALL_NOTICE", title.take(80))
            } else {
                for (tenant in selectedTenants) {
                    db.collection("notifications").document().set(
                        mapOf(
                            "tenantId" to tenant.id,
                            "studentEmail" to tenant.studentEmail,
                            "studentUid" to tenant.studentUid,
                            "title" to title.trim().take(100),
                            "message" to message.trim().take(400),
                            "notificationType" to type.name,
                            "billingMonth" to billingMonth.take(20),
                            "amountDue" to if (type == NotificationType.MONTHLY_RENT) tenant.monthlyRent else 0L,
                            "readFlag" to false,
                            "createdBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                logAdminAction("SEND_TARGET_NOTICE", "$title (${selectedTenants.size} students)")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "pg_announcements")
            Result.failure(e)
        }
    }

    suspend fun updateComplaintStatus(
        complaint: Complaint,
        newStatus: ComplaintStatus,
        adminReply: String
    ): Result<Unit> {
        val docPath = "complaints/${complaint.id}"
        return try {
            requireUserId()
            db.collection("complaints").document(complaint.id).update(
                mapOf(
                    "complaintStatus" to newStatus.name,
                    "adminReply" to adminReply.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("UPDATE_COMPLAINT", "${complaint.studentName} -> ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLeaveStatus(
        request: LeaveRequest,
        newStatus: LeaveApprovalStatus,
        adminNote: String
    ): Result<Unit> {
        val docPath = "leave_requests/${request.id}"
        return try {
            requireUserId()
            db.collection("leave_requests").document(request.id).update(
                mapOf(
                    "approvalStatus" to newStatus.name,
                    "adminNote" to adminNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("UPDATE_LEAVE", "${request.studentName} (${request.fromDate}) -> ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFoodMenuDay(
        dayOfWeek: String,
        breakfast: String,
        lunch: String,
        snacks: String,
        dinner: String
    ): Result<Unit> {
        val key = dayOfWeek.uppercase()
        val docPath = "food_menu/$key"
        return try {
            val adminUid = requireUserId()
            val ref = db.collection("food_menu").document(key)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "breakfast" to breakfast.trim().take(200),
                        "lunch" to lunch.trim().take(200),
                        "snacks" to snacks.trim().take(200),
                        "dinner" to dinner.trim().take(200),
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "dayOfWeek" to key,
                        "breakfast" to breakfast.trim().take(200),
                        "lunch" to lunch.trim().take(200),
                        "snacks" to snacks.trim().take(200),
                        "dinner" to dinner.trim().take(200),
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAdminAction("UPDATE_MENU", "Updated $key food menu")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePgSettings(settings: PgSettings): Result<Unit> {
        val docPath = "pg_settings/config"
        return try {
            val adminUid = requireUserId()
            val ref = db.collection("pg_settings").document("config")
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "pgName" to settings.pgName.trim().take(80),
                        "pgAddress" to settings.pgAddress.trim().take(200),
                        "wardenName" to settings.wardenName.trim().take(80),
                        "wardenPhone" to settings.wardenPhone.trim().take(20),
                        "upiId" to settings.upiId.trim().take(80),
                        "totalRooms" to settings.totalRooms.coerceIn(1L, 500L),
                        "defaultMonthlyRent" to settings.defaultMonthlyRent.coerceIn(0L, 500000L),
                        "defaultEntryFee" to settings.defaultEntryFee.coerceIn(0L, 500000L),
                        "pgRulesText" to settings.pgRulesText.trim().take(1500),
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "pgName" to settings.pgName.trim().take(80),
                        "pgAddress" to settings.pgAddress.trim().take(200),
                        "wardenName" to settings.wardenName.trim().take(80),
                        "wardenPhone" to settings.wardenPhone.trim().take(20),
                        "upiId" to settings.upiId.trim().take(80),
                        "totalRooms" to settings.totalRooms.coerceIn(1L, 500L),
                        "defaultMonthlyRent" to settings.defaultMonthlyRent.coerceIn(0L, 500000L),
                        "defaultEntryFee" to settings.defaultEntryFee.coerceIn(0L, 500000L),
                        "pgRulesText" to settings.pgRulesText.trim().take(1500),
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAdminAction("UPDATE_SETTINGS", "Updated PG settings & rules")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
