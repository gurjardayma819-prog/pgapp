package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountStatus
import com.example.data.model.AdminAnalyticsSummary
import com.example.data.model.AdminLog
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.FoodMenuDay
import com.example.data.model.LeaveApprovalStatus
import com.example.data.model.LeaveRequest
import com.example.data.model.MonthlyIncomePoint
import com.example.data.model.NotificationType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PgAnnouncement
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.repository.PgRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AdminViewModel(
    private val repository: PgRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error in $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val usersState = repository.observeAllUsers(currentUserId).asUiState("users")
    val tenantsState = repository.observeAllTenants(currentUserId).asUiState("tenants")
    val feeRecordsState = repository.observeAllFeeRecords(currentUserId).asUiState("fee records")
    val complaintsState = repository.observeAllComplaints(currentUserId).asUiState("complaints")
    val leaveRequestsState = repository.observeAllLeaveRequests(currentUserId).asUiState("leave requests")
    val foodMenuState = repository.observeFoodMenu(currentUserId).asUiState("food menu")
    val announcementsState = repository.observeAnnouncements(currentUserId).asUiState("announcements")
    val adminLogsState = repository.observeAdminLogs(currentUserId).asUiState("admin logs")
    val settingsState = repository.observePgSettings(currentUserId).asUiState("pg settings")

    val currentBillingMonth: String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)

    val analyticsState: StateFlow<AdminAnalyticsSummary> = combine(
        tenantsState,
        feeRecordsState,
        complaintsState,
        leaveRequestsState,
        settingsState
    ) { tenantsUi, feesUi, complaintsUi, leavesUi, settingsUi ->
        val tenants = (tenantsUi as? UiState.Success)?.data ?: emptyList()
        val records = (feesUi as? UiState.Success)?.data ?: emptyList()
        val complaints = (complaintsUi as? UiState.Success)?.data ?: emptyList()
        val leaves = (leavesUi as? UiState.Success)?.data ?: emptyList()
        val settings = (settingsUi as? UiState.Success)?.data ?: PgSettings()
        computeAnalytics(tenants, records, complaints, leaves, settings, currentBillingMonth)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AdminAnalyticsSummary()
    )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun updateUserRoleAndStatus(user: UserAccount, newRole: UserRole, newStatus: AccountStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserRoleAndStatus(user, newRole, newStatus)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "${user.displayName} updated (${newRole.name} • ${newStatus.name})" },
                onFailure = { it.localizedMessage ?: "Failed to update user" }
            )
        }
    }

    fun saveTenant(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveTenantByAdmin(
                existingTenant = existingTenant,
                studentName = studentName,
                studentEmail = studentEmail,
                fatherName = fatherName,
                motherName = motherName,
                phone = phone,
                parentPhone = parentPhone,
                permanentAddress = permanentAddress,
                homeCityState = homeCityState,
                instituteOrCompany = instituteOrCompany,
                rawAadhaar = rawAadhaar,
                emergencyContact = emergencyContact,
                roomNumber = roomNumber,
                bedLabel = bedLabel,
                joiningDate = joiningDate,
                monthlyRent = monthlyRent,
                entryFee = entryFee,
                entryFeePaid = entryFeePaid,
                dueDayOfMonth = dueDayOfMonth,
                residenceStatus = residenceStatus
            )
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { if (existingTenant == null) "Student added to Room $roomNumber" else "Student updated" },
                onFailure = { it.localizedMessage ?: "Failed to save student" }
            )
        }
    }

    fun deleteTenant(tenant: PgTenant) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTenant(tenant)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Removed ${tenant.studentName}" },
                onFailure = { it.localizedMessage ?: "Failed to remove student" }
            )
        }
    }

    fun recordFeePayment(
        existingRecordId: String?,
        tenant: PgTenant,
        feeType: FeeType,
        billingMonth: String,
        amountDue: Long,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.recordFeePayment(
                existingRecordId = existingRecordId,
                tenant = tenant,
                feeType = feeType,
                billingMonth = billingMonth,
                amountDue = amountDue,
                amountPaid = amountPaid,
                paymentMethod = paymentMethod,
                transactionRef = transactionRef,
                notes = notes
            )
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Recorded ₹$amountPaid for ${tenant.studentName}" },
                onFailure = { it.localizedMessage ?: "Failed to record payment" }
            )
        }
    }

    fun generateMonthlyRentAndNotify() {
        val tenants = (tenantsState.value as? UiState.Success)?.data ?: emptyList()
        val records = (feeRecordsState.value as? UiState.Success)?.data ?: emptyList()
        if (tenants.isEmpty()) {
            _actionMessage.value = "Add at least one student first"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.generateMonthlyRentBatch(tenants, records, currentBillingMonth)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { count -> "Synced $currentBillingMonth fees & sent $count reminder(s)" },
                onFailure = { it.localizedMessage ?: "Failed to generate monthly alerts" }
            )
        }
    }

    fun sendNotification(
        title: String,
        message: String,
        type: NotificationType,
        selectedTenants: List<PgTenant>?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sendBroadcastOrTargetedNotice(
                title = title,
                message = message,
                type = type,
                selectedTenants = selectedTenants,
                billingMonth = currentBillingMonth
            )
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = {
                    if (selectedTenants == null) "Broadcast sent to all PG students"
                    else "Sent to ${selectedTenants.size} student(s)"
                },
                onFailure = { it.localizedMessage ?: "Failed to send notification" }
            )
        }
    }

    fun updateComplaint(complaint: Complaint, status: ComplaintStatus, reply: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateComplaintStatus(complaint, status, reply)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Complaint updated to ${status.label}" },
                onFailure = { it.localizedMessage ?: "Failed to update complaint" }
            )
        }
    }

    fun updateLeave(request: LeaveRequest, status: LeaveApprovalStatus, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateLeaveStatus(request, status, note)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Leave ${status.label} for ${request.studentName}" },
                onFailure = { it.localizedMessage ?: "Failed to update leave" }
            )
        }
    }

    fun saveMenuDay(dayOfWeek: String, breakfast: String, lunch: String, snacks: String, dinner: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveFoodMenuDay(dayOfWeek, breakfast, lunch, snacks, dinner)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "$dayOfWeek food menu saved" },
                onFailure = { it.localizedMessage ?: "Failed to save menu" }
            )
        }
    }

    fun savePgSettings(settings: PgSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePgSettings(settings)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "PG rules & settings updated" },
                onFailure = { it.localizedMessage ?: "Failed to update settings" }
            )
        }
    }

    private fun computeAnalytics(
        tenants: List<PgTenant>,
        records: List<FeeRecord>,
        complaints: List<Complaint>,
        leaves: List<LeaveRequest>,
        settings: PgSettings,
        currentMonth: String
    ): AdminAnalyticsSummary {
        val totalIncomeCollected = records.sumOf { it.amountPaid }
        val totalPendingDues = records.sumOf { it.balanceRemaining }

        val monthRecords = records.filter {
            it.parsedFeeType() == FeeType.MONTHLY_RENT && it.billingMonth == currentMonth
        }
        val currentMonthCollected = monthRecords.sumOf { it.amountPaid }
        val currentMonthPending = monthRecords.sumOf { it.balanceRemaining }
        val currentMonthDue = monthRecords.sumOf { it.amountDue }

        val entryRecords = records.filter { it.parsedFeeType() == FeeType.ENTRY_FEE }
        val entryFeesCollected = entryRecords.sumOf { it.amountPaid }
        val entryFeesPending = entryRecords.sumOf { it.balanceRemaining }

        val activeTenants = tenants.filter { it.parsedStatus() != ResidenceStatus.VACATED }
        val paidCount = monthRecords.count { it.parsedPaymentStatus() == PaymentStatus.PAID }
        val partialCount = monthRecords.count { it.parsedPaymentStatus() == PaymentStatus.PARTIAL }
        val pendingCount = (activeTenants.size - paidCount - partialCount).coerceAtLeast(0)

        val expected = if (currentMonthDue > 0L) currentMonthDue else activeTenants.sumOf { it.monthlyRent }
        val rate = if (expected > 0L) {
            ((currentMonthCollected.toDouble() / expected.toDouble()) * 100).toInt().coerceIn(0, 100)
        } else 0

        val monthFormatter = SimpleDateFormat("yyyy-MM", Locale.US)
        val labelFormatter = SimpleDateFormat("MMM", Locale.getDefault())
        val trend = (5 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -offset)
            val key = monthFormatter.format(cal.time)
            val label = labelFormatter.format(cal.time)
            val recs = records.filter { it.billingMonth == key }
            MonthlyIncomePoint(
                billingMonth = key,
                label = label,
                collectedAmount = recs.sumOf { it.amountPaid },
                pendingAmount = recs.sumOf { it.balanceRemaining }
            )
        }

        return AdminAnalyticsSummary(
            totalIncomeCollected = totalIncomeCollected,
            totalPendingDues = totalPendingDues,
            currentMonthCollected = currentMonthCollected,
            currentMonthDue = currentMonthPending,
            entryFeesCollected = entryFeesCollected,
            entryFeesPending = entryFeesPending,
            activeStudentsCount = activeTenants.size,
            totalStudentsCount = tenants.size,
            totalRoomsCount = settings.totalRooms.toInt(),
            openComplaintsCount = complaints.count { it.parsedStatus() != ComplaintStatus.RESOLVED },
            pendingLeavesCount = leaves.count { it.parsedStatus() == LeaveApprovalStatus.PENDING },
            paidCountThisMonth = paidCount,
            partialCountThisMonth = partialCount,
            pendingCountThisMonth = pendingCount,
            collectionRatePercent = rate,
            monthlyTrend = trend
        )
    }

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
