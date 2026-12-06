package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    ADMIN,
    STUDENT;

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw.uppercase() } ?: STUDENT
    }
}

enum class AccountStatus {
    ACTIVE,
    SUSPENDED;

    companion object {
        fun fromRaw(raw: String): AccountStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ACTIVE
    }
}

enum class ResidenceStatus(val label: String) {
    ACTIVE("Active"),
    NOTICE("On Notice"),
    VACATED("Checked Out");

    companion object {
        fun fromRaw(raw: String): ResidenceStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ACTIVE
    }
}

enum class FeeType(val label: String) {
    ENTRY_FEE("Entry Fee"),
    MONTHLY_RENT("Monthly Rent");

    companion object {
        fun fromRaw(raw: String): FeeType =
            entries.firstOrNull { it.name == raw.uppercase() } ?: MONTHLY_RENT
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    PENDING("Pending"),
    OVERDUE("Overdue");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: PENDING
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    NETBANKING("Net Banking"),
    CASH("Cash"),
    NONE("Unpaid");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw.uppercase() } ?: NONE
    }
}

enum class NotificationType(val label: String) {
    ENTRY_FEE("Entry Fee"),
    MONTHLY_RENT("Fees Reminder"),
    HOLIDAY("PG Chhutti"),
    FOOD_MENU("Aaj ka Menu"),
    EVENT("Function/Event"),
    RULES("PG Rules"),
    GENERAL("Update");

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw.uppercase() } ?: GENERAL
    }
}

enum class ComplaintCategory(val label: String) {
    FOOD("Food"),
    WATER("Water"),
    ELECTRICITY("Electricity"),
    CLEANING("Cleaning"),
    WIFI("WiFi"),
    ROOM("Room"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): ComplaintCategory =
            entries.firstOrNull { it.name == raw.uppercase() } ?: OTHER
    }
}

enum class ComplaintStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String): ComplaintStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: PENDING
    }
}

enum class LeaveApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): LeaveApprovalStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: PENDING
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String? = null,
    val role: String = UserRole.STUDENT.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedRole(): UserRole = UserRole.fromRaw(role)
    fun parsedStatus(): AccountStatus = AccountStatus.fromRaw(accountStatus)
}

@Keep
@IgnoreExtraProperties
data class PgTenant(
    @DocumentId val id: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentUid: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val phone: String = "",
    val parentPhone: String = "",
    val permanentAddress: String = "",
    val homeCityState: String = "",
    val instituteOrCompany: String = "",
    val aadhaarEncrypted: String = "",
    val aadhaarLast4: String = "",
    val aadhaarPhotoUri: String = "",
    val passportPhotoUri: String = "",
    val emergencyContact: String = "",
    val roomNumber: String = "",
    val bedLabel: String = "",
    val joiningDate: String = "",
    val monthlyRent: Long = 0L,
    val entryFee: Long = 0L,
    val entryFeePaid: Boolean = false,
    val dueDayOfMonth: Long = 5L,
    val residenceStatus: String = ResidenceStatus.ACTIVE.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): ResidenceStatus = ResidenceStatus.fromRaw(residenceStatus)
}

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentUid: String = "",
    val roomNumber: String = "",
    val feeType: String = FeeType.MONTHLY_RENT.name,
    val billingMonth: String = "",
    val dueDate: String = "",
    val amountDue: Long = 0L,
    val amountPaid: Long = 0L,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentMethod: String = PaymentMethod.NONE.name,
    val transactionRef: String = "",
    val notes: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedFeeType(): FeeType = FeeType.fromRaw(feeType)
    fun parsedPaymentStatus(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)
    fun parsedPaymentMethod(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    val balanceRemaining: Long get() = (amountDue - amountPaid).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class FeeNotification(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val studentEmail: String = "",
    val studentUid: String = "",
    val title: String = "",
    val message: String = "",
    val notificationType: String = NotificationType.MONTHLY_RENT.name,
    val billingMonth: String = "",
    val amountDue: Long = 0L,
    val readFlag: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): NotificationType = NotificationType.fromRaw(notificationType)
}

@Keep
@IgnoreExtraProperties
data class PgAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val noticeType: String = NotificationType.GENERAL.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): NotificationType = NotificationType.fromRaw(noticeType)
}

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentUid: String = "",
    val roomNumber: String = "",
    val category: String = ComplaintCategory.OTHER.name,
    val description: String = "",
    val photoUri: String = "",
    val complaintStatus: String = ComplaintStatus.PENDING.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCategory(): ComplaintCategory = ComplaintCategory.fromRaw(category)
    fun parsedStatus(): ComplaintStatus = ComplaintStatus.fromRaw(complaintStatus)
}

@Keep
@IgnoreExtraProperties
data class FoodMenuDay(
    @DocumentId val id: String = "",
    val dayOfWeek: String = "MONDAY",
    val breakfast: String = "",
    val lunch: String = "",
    val snacks: String = "",
    val dinner: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentUid: String = "",
    val roomNumber: String = "",
    val fromDate: String = "",
    val toDate: String = "",
    val reason: String = "",
    val approvalStatus: String = LeaveApprovalStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): LeaveApprovalStatus = LeaveApprovalStatus.fromRaw(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class PgSettings(
    @DocumentId val id: String = "",
    val pgName: String = "Divyanshi Girls PG",
    val pgAddress: String = "121, Sultan Nagar, Behind Rajasthali Coaching, Gujar Ki Thadi, Jaipur",
    val wardenName: String = "Divyanshi Warden",
    val wardenPhone: String = "+91 9799717929",
    val upiId: String = "divyanshipg@upi",
    val totalRooms: Long = 20L,
    val defaultMonthlyRent: Long = 7000L,
    val defaultEntryFee: Long = 2500L,
    val pgRulesText: String = "1. Gate closes at 9:30 PM.\n2. Inform warden via Leave Request before going outstation.\n3. Keep rooms & common dining clean.\n4. Pay monthly fees on or before the 5th.",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object PgBrandInfo {
    const val PRIMARY_PHONE = "9799717929"
    const val PRIMARY_PHONE_FORMATTED = "+91 9799717929"
    const val INSTAGRAM_HANDLE = "@divyanshigirlspg2026"
    const val INSTAGRAM_URL = "https://www.instagram.com/divyanshigirlspg2026?gwpx=MXdnZWNwNDRjZGNobg=="
    const val ADDRESS_HINDI = "121, सुल्तान नगर, राजस्थली कोचिंग के पीछे, गुर्जर की थड़ी, जयपुर"
    const val ADDRESS_EN = "121, Sultan Nagar, Behind Rajasthali Coaching, Gujar Ki Thadi, Jaipur"
}

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MonthlyIncomePoint(
    val billingMonth: String,
    val label: String,
    val collectedAmount: Long,
    val pendingAmount: Long
)

data class AdminAnalyticsSummary(
    val totalIncomeCollected: Long = 0L,
    val totalPendingDues: Long = 0L,
    val currentMonthCollected: Long = 0L,
    val currentMonthDue: Long = 0L,
    val entryFeesCollected: Long = 0L,
    val entryFeesPending: Long = 0L,
    val activeStudentsCount: Int = 0,
    val totalStudentsCount: Int = 0,
    val totalRoomsCount: Int = 20,
    val openComplaintsCount: Int = 0,
    val pendingLeavesCount: Int = 0,
    val paidCountThisMonth: Int = 0,
    val partialCountThisMonth: Int = 0,
    val pendingCountThisMonth: Int = 0,
    val collectionRatePercent: Int = 0,
    val monthlyTrend: List<MonthlyIncomePoint> = emptyList()
)

data class UserSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val accountStatus: AccountStatus
)
