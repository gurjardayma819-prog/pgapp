package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ComplaintCategory
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.NotificationType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.data.model.UiState
import com.example.data.repository.PgRepository
import com.example.notifications.NotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StudentViewModel(
    private val repository: PgRepository,
    private val currentUserId: String,
    private val studentEmail: String
) : ViewModel() {

    private var syncedAutoAlerts = false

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

    val tenantsState = repository.observeStudentTenants(currentUserId, studentEmail).asUiState("student profile")
    val feeRecordsState = repository.observeStudentFeeRecords(currentUserId, studentEmail).asUiState("fee records")
    val notificationsState = repository.observeStudentNotifications(currentUserId, studentEmail).asUiState("notifications")
    val announcementsState = repository.observeAnnouncements(currentUserId).asUiState("announcements")
    val complaintsState = repository.observeStudentComplaints(currentUserId, studentEmail).asUiState("complaints")
    val leaveRequestsState = repository.observeStudentLeaveRequests(currentUserId, studentEmail).asUiState("leave requests")
    val foodMenuState = repository.observeFoodMenu(currentUserId).asUiState("food menu")
    val settingsState = repository.observePgSettings(currentUserId).asUiState("pg settings")

    val currentBillingMonth: String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun registerOrUpdateKyc(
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
        joiningDate: String
    ) {
        val settings = (settingsState.value as? UiState.Success)?.data ?: PgSettings()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerOrUpdateStudentKyc(
                existingTenant = existingTenant,
                studentName = studentName,
                fatherName = fatherName,
                motherName = motherName,
                phone = phone,
                parentPhone = parentPhone,
                permanentAddress = permanentAddress,
                homeCityState = homeCityState,
                instituteOrCompany = instituteOrCompany,
                rawAadhaar = rawAadhaar,
                aadhaarPhotoUri = aadhaarPhotoUri,
                passportPhotoUri = passportPhotoUri,
                emergencyContact = emergencyContact,
                preferredRoom = preferredRoom,
                joiningDate = joiningDate,
                defaultRent = settings.defaultMonthlyRent,
                defaultEntryFee = settings.defaultEntryFee
            )
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { if (existingTenant == null) "PG Registration Submitted!" else "Profile Updated!" },
                onFailure = { it.localizedMessage ?: "Failed to save profile" }
            )
        }
    }

    fun submitComplaint(tenant: PgTenant, category: ComplaintCategory, description: String, photoUri: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitComplaint(tenant, category, description, photoUri)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Complaint submitted to PG Admin" },
                onFailure = { it.localizedMessage ?: "Failed to submit complaint" }
            )
        }
    }

    fun submitLeaveRequest(tenant: PgTenant, fromDate: String, toDate: String, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitLeaveRequest(tenant, fromDate, toDate, reason)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Leave request sent for approval" },
                onFailure = { it.localizedMessage ?: "Failed to send leave request" }
            )
        }
    }

    fun submitUpiPaymentRef(recordId: String, method: PaymentMethod, ref: String, notes: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitStudentPaymentRef(recordId, method, ref, notes)
            _isBusy.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Payment reference saved! Warden will verify shortly." },
                onFailure = { it.localizedMessage ?: "Failed to save reference" }
            )
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun checkAndSyncMonthlyReminders(
        context: Context,
        tenants: List<PgTenant>,
        feeRecords: List<FeeRecord>
    ) {
        if (syncedAutoAlerts || tenants.isEmpty()) return
        syncedAutoAlerts = true

        viewModelScope.launch {
            val cal = Calendar.getInstance()
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val monthDisplay = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)

            tenants.filter { it.parsedStatus() != ResidenceStatus.VACATED }.forEach { tenant ->
                if (tenant.entryFee > 0L && !tenant.entryFeePaid) {
                    val title = "Divyanshi PG: Entry Fee Due"
                    val msg = "Your PG admission entry fee of ₹${tenant.entryFee} (Room ${tenant.roomNumber}) is pending."
                    val created = repository.createAutoMonthlyNotificationIfNeeded(
                        tenant = tenant,
                        billingMonth = currentBillingMonth,
                        title = title,
                        message = msg,
                        type = NotificationType.ENTRY_FEE,
                        amountDue = tenant.entryFee
                    ).getOrDefault(false)
                    if (created) {
                        NotificationHelper.showFeeReminderNotification(
                            context = context,
                            notificationId = ("entry_${tenant.id}_$currentBillingMonth").hashCode(),
                            title = title,
                            message = msg
                        )
                    }
                }

                // Trigger 3 days before dueDate
                val reminderTriggerDay = (tenant.dueDayOfMonth - 3L).coerceAtLeast(1L)
                val monthRecord = feeRecords.firstOrNull {
                    it.tenantId == tenant.id &&
                        it.parsedFeeType() == FeeType.MONTHLY_RENT &&
                        it.billingMonth == currentBillingMonth
                }
                val settled = monthRecord?.parsedPaymentStatus() == PaymentStatus.PAID
                val due = monthRecord?.balanceRemaining ?: tenant.monthlyRent
                if (!settled && due > 0L && dayOfMonth >= reminderTriggerDay) {
                    val title = "Divyanshi PG: Fee Reminder ($monthDisplay)"
                    val msg = "Room ${tenant.roomNumber} monthly fee of ₹$due is due on Day ${tenant.dueDayOfMonth}."
                    val created = repository.createAutoMonthlyNotificationIfNeeded(
                        tenant = tenant,
                        billingMonth = currentBillingMonth,
                        title = title,
                        message = msg,
                        type = NotificationType.MONTHLY_RENT,
                        amountDue = due
                    ).getOrDefault(false)
                    if (created) {
                        NotificationHelper.showFeeReminderNotification(
                            context = context,
                            notificationId = ("rent_${tenant.id}_$currentBillingMonth").hashCode(),
                            title = title,
                            message = msg
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "StudentVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
