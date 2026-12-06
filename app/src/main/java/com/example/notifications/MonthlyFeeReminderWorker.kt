package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.NotificationType
import com.example.data.model.PaymentStatus
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.data.repository.PgRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class MonthlyFeeReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val user = Firebase.auth.currentUser ?: return Result.success()
        val email = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return Result.success()

        return try {
            val databaseId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val repository = PgRepository(db)

            val tenantSnap = db.collection("tenants")
                .whereEqualTo("studentEmail", email)
                .get()
                .await()

            val tenants = tenantSnap.toObjects(
                PgTenant::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.parsedStatus() != ResidenceStatus.VACATED }

            if (tenants.isEmpty()) return Result.success()

            val feeSnap = db.collection("fee_records")
                .whereEqualTo("studentEmail", email)
                .get()
                .await()

            val feeRecords = feeSnap.toObjects(
                FeeRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val cal = Calendar.getInstance()
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val currentMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
            val monthDisplay = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)

            tenants.forEach { tenant ->
                if (tenant.entryFee > 0L && !tenant.entryFeePaid) {
                    val entryTitle = "Divyanshi PG: Entry Fee Due"
                    val entryMsg = "Your PG admission entry fee of ₹${tenant.entryFee} (Room ${tenant.roomNumber}) is pending."
                    val created = repository.createAutoMonthlyNotificationIfNeeded(
                        tenant = tenant,
                        billingMonth = currentMonth,
                        title = entryTitle,
                        message = entryMsg,
                        type = NotificationType.ENTRY_FEE,
                        amountDue = tenant.entryFee
                    ).getOrDefault(false)

                    if (created) {
                        NotificationHelper.showFeeReminderNotification(
                            context = applicationContext,
                            notificationId = ("entry_${tenant.id}_$currentMonth").hashCode(),
                            title = entryTitle,
                            message = entryMsg
                        )
                    }
                }

                // Trigger reminder 3 days before dueDate (dueDayOfMonth - 3)
                val reminderTriggerDay = (tenant.dueDayOfMonth - 3L).coerceAtLeast(1L)
                val monthRecord = feeRecords.firstOrNull {
                    it.tenantId == tenant.id &&
                        it.parsedFeeType() == FeeType.MONTHLY_RENT &&
                        it.billingMonth == currentMonth
                }
                val isMonthSettled = monthRecord?.parsedPaymentStatus() == PaymentStatus.PAID
                val dueAmount = monthRecord?.balanceRemaining ?: tenant.monthlyRent

                if (!isMonthSettled && dueAmount > 0L && dayOfMonth >= reminderTriggerDay) {
                    val rentTitle = "Divyanshi PG: Monthly Fee Reminder ($monthDisplay)"
                    val rentMsg = "Reminder: Room ${tenant.roomNumber} fee of ₹$dueAmount is due on Day ${tenant.dueDayOfMonth}."
                    val created = repository.createAutoMonthlyNotificationIfNeeded(
                        tenant = tenant,
                        billingMonth = currentMonth,
                        title = rentTitle,
                        message = rentMsg,
                        type = NotificationType.MONTHLY_RENT,
                        amountDue = dueAmount
                    ).getOrDefault(false)

                    if (created) {
                        NotificationHelper.showFeeReminderNotification(
                            context = applicationContext,
                            notificationId = ("rent_${tenant.id}_$currentMonth").hashCode(),
                            title = rentTitle,
                            message = rentMsg
                        )
                    }
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "divyanshi_pg_monthly_fee_reminder_work"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<MonthlyFeeReminderWorker>(
                12, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
