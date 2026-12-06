package com.example.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FeeType
import com.example.data.model.NotificationType
import com.example.data.model.PaymentMethod
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.utils.CryptoUtils

@Composable
fun AddEditTenantDialog(
    existingTenant: PgTenant?,
    defaultRent: Long,
    defaultEntryFee: Long,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var studentName by remember { mutableStateOf(existingTenant?.studentName ?: "") }
    var studentEmail by remember { mutableStateOf(existingTenant?.studentEmail ?: "") }
    var fatherName by remember { mutableStateOf(existingTenant?.fatherName ?: "") }
    var motherName by remember { mutableStateOf(existingTenant?.motherName ?: "") }
    var phone by remember { mutableStateOf(existingTenant?.phone ?: "") }
    var parentPhone by remember { mutableStateOf(existingTenant?.parentPhone ?: "") }
    var permanentAddress by remember { mutableStateOf(existingTenant?.permanentAddress ?: "") }
    var homeCityState by remember { mutableStateOf(existingTenant?.homeCityState ?: "") }
    var instituteOrCompany by remember { mutableStateOf(existingTenant?.instituteOrCompany ?: "") }
    var rawAadhaar by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf(existingTenant?.emergencyContact ?: "") }
    var roomNumber by remember { mutableStateOf(existingTenant?.roomNumber ?: "") }
    var bedLabel by remember { mutableStateOf(existingTenant?.bedLabel ?: "Bed A") }
    var joiningDate by remember { mutableStateOf(existingTenant?.joiningDate ?: "") }
    var monthlyRentText by remember { mutableStateOf((existingTenant?.monthlyRent ?: defaultRent).toString()) }
    var entryFeeText by remember { mutableStateOf((existingTenant?.entryFee ?: defaultEntryFee).toString()) }
    var entryFeePaid by remember { mutableStateOf(existingTenant?.entryFeePaid ?: false) }
    var dueDayText by remember { mutableStateOf((existingTenant?.dueDayOfMonth ?: 5L).toString()) }
    var status by remember { mutableStateOf(existingTenant?.parsedStatus() ?: ResidenceStatus.ACTIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTenant == null) "Add PG Student" else "Edit Student & Room") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tenant_name_input")
                )
                OutlinedTextField(
                    value = studentEmail,
                    onValueChange = { studentEmail = it },
                    label = { Text("Student Google Email *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("tenant_email_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Student Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = parentPhone,
                        onValueChange = { parentPhone = it },
                        label = { Text("Parent Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("Father's Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = motherName,
                        onValueChange = { motherName = it },
                        label = { Text("Mother's Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = instituteOrCompany,
                    onValueChange = { instituteOrCompany = it },
                    label = { Text("College / Coaching / Company") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = permanentAddress,
                    onValueChange = { permanentAddress = it },
                    label = { Text("Permanent Address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = homeCityState,
                        onValueChange = { homeCityState = it },
                        label = { Text("City / State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = emergencyContact,
                        onValueChange = { emergencyContact = it },
                        label = { Text("Emergency #") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = rawAadhaar,
                    onValueChange = { rawAadhaar = it.filter(Char::isDigit).take(12) },
                    label = {
                        Text(
                            if (existingTenant?.aadhaarLast4?.isNotBlank() == true)
                                "New Aadhaar (Saved: XXXX-${existingTenant.aadhaarLast4})"
                            else "12-Digit Aadhaar (Encrypted)"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomNumber,
                        onValueChange = { roomNumber = it },
                        label = { Text("Room # *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tenant_room_input")
                    )
                    OutlinedTextField(
                        value = bedLabel,
                        onValueChange = { bedLabel = it },
                        label = { Text("Bed") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = joiningDate,
                        onValueChange = { joiningDate = it },
                        label = { Text("Joining (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter(Char::isDigit) },
                        label = { Text("Due Day (1-28)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyRentText,
                        onValueChange = { monthlyRentText = it.filter(Char::isDigit) },
                        label = { Text("Monthly Rent (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("tenant_rent_input")
                    )
                    OutlinedTextField(
                        value = entryFeeText,
                        onValueChange = { entryFeeText = it.filter(Char::isDigit) },
                        label = { Text("Entry Fee (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("tenant_entry_fee_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Entry Fee Paid", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = entryFeePaid,
                        onCheckedChange = { entryFeePaid = it },
                        modifier = Modifier.testTag("tenant_entry_fee_paid_switch")
                    )
                }
                Text("Residence Status", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResidenceStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) }
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = studentName.trim()
                    val cleanEmail = studentEmail.trim().lowercase()
                    val cleanRoom = roomNumber.trim()
                    val rent = monthlyRentText.toLongOrNull() ?: 0L
                    val entry = entryFeeText.toLongOrNull() ?: 0L
                    val dueDay = (dueDayText.toLongOrNull() ?: 5L).coerceIn(1L, 28L)

                    when {
                        cleanName.length < 2 -> validationError = "Enter student name (min 2 chars)"
                        !cleanEmail.contains("@") -> validationError = "Enter a valid Google email"
                        cleanRoom.isEmpty() -> validationError = "Room number is required"
                        else -> onSave(
                            cleanName,
                            cleanEmail,
                            fatherName.trim(),
                            motherName.trim(),
                            phone.trim(),
                            parentPhone.trim(),
                            permanentAddress.trim(),
                            homeCityState.trim(),
                            instituteOrCompany.trim(),
                            rawAadhaar.trim(),
                            emergencyContact.trim(),
                            cleanRoom,
                            bedLabel.trim(),
                            joiningDate.trim(),
                            rent.coerceIn(0L, 500000L),
                            entry.coerceIn(0L, 500000L),
                            entryFeePaid,
                            dueDay,
                            status
                        )
                    }
                },
                modifier = Modifier.testTag("save_tenant_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TenantKycDetailDialog(
    tenant: PgTenant,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    var showDecryptedAadhaar by remember { mutableStateOf(false) }
    val decrypted = remember(tenant.aadhaarEncrypted, showDecryptedAadhaar) {
        if (showDecryptedAadhaar) CryptoUtils.decryptAadhaar(tenant.aadhaarEncrypted) else ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${tenant.studentName} • KYC Profile") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DetailRow("Room & Bed", "Room ${tenant.roomNumber} (${tenant.bedLabel.ifBlank { "-" }})")
                DetailRow("Status", tenant.parsedStatus().label)
                DetailRow("Joining Date", tenant.joiningDate.ifBlank { "Not set" })
                DetailRow("Email", tenant.studentEmail)
                DetailRow("Phone", tenant.phone.ifBlank { "Not provided" })
                DetailRow("Father's Name", tenant.fatherName.ifBlank { "Not provided" })
                DetailRow("Mother's Name", tenant.motherName.ifBlank { "Not provided" })
                DetailRow("Parent Phone", tenant.parentPhone.ifBlank { "Not provided" })
                DetailRow("Emergency Contact", tenant.emergencyContact.ifBlank { "Not provided" })
                DetailRow("College / Work", tenant.instituteOrCompany.ifBlank { "Not provided" })
                DetailRow("City / State", tenant.homeCityState.ifBlank { "Not provided" })
                DetailRow("Permanent Address", tenant.permanentAddress.ifBlank { "Not provided" })
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Aadhaar (AES-256 Encrypted)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (showDecryptedAadhaar && decrypted.isNotBlank()) decrypted
                            else CryptoUtils.formatMaskedAadhaar(tenant.aadhaarLast4),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (tenant.aadhaarEncrypted.isNotBlank()) {
                        IconButton(onClick = { showDecryptedAadhaar = !showDecryptedAadhaar }) {
                            Icon(
                                if (showDecryptedAadhaar) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Aadhaar visibility"
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEdit) { Text("Edit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun RecordPaymentDialog(
    tenant: PgTenant,
    defaultBillingMonth: String,
    initialFeeType: FeeType = FeeType.MONTHLY_RENT,
    initialAmountPaid: Long? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        feeType: FeeType,
        billingMonth: String,
        amountDue: Long,
        amountPaid: Long,
        method: PaymentMethod,
        transactionRef: String,
        notes: String
    ) -> Unit
) {
    var feeType by remember { mutableStateOf(initialFeeType) }
    var billingMonth by remember {
        mutableStateOf(if (initialFeeType == FeeType.ENTRY_FEE) "ADMISSION" else defaultBillingMonth)
    }
    var amountDueText by remember {
        mutableStateOf(
            if (initialFeeType == FeeType.ENTRY_FEE) tenant.entryFee.toString()
            else tenant.monthlyRent.toString()
        )
    }
    var amountPaidText by remember {
        mutableStateOf(
            (initialAmountPaid ?: if (initialFeeType == FeeType.ENTRY_FEE) tenant.entryFee else tenant.monthlyRent).toString()
        )
    }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var transactionRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Fee Payment") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${tenant.studentName} • Room ${tenant.roomNumber}", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeeType.entries.forEach { option ->
                        FilterChip(
                            selected = feeType == option,
                            onClick = {
                                feeType = option
                                if (option == FeeType.ENTRY_FEE) {
                                    billingMonth = "ADMISSION"
                                    amountDueText = tenant.entryFee.toString()
                                    amountPaidText = tenant.entryFee.toString()
                                } else {
                                    billingMonth = defaultBillingMonth
                                    amountDueText = tenant.monthlyRent.toString()
                                    amountPaidText = tenant.monthlyRent.toString()
                                }
                            },
                            label = { Text(option.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = billingMonth,
                    onValueChange = { billingMonth = it },
                    label = { Text("Billing Month (YYYY-MM / ADMISSION)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountDueText,
                        onValueChange = { amountDueText = it.filter(Char::isDigit) },
                        label = { Text("Total Due (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountPaidText,
                        onValueChange = { amountPaidText = it.filter(Char::isDigit) },
                        label = { Text("Amount Paid (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("payment_amount_paid_input")
                    )
                }
                Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.CARD, PaymentMethod.NETBANKING).forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = transactionRef,
                    onValueChange = { transactionRef = it },
                    label = { Text("UTR / Transaction Ref (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Receipt Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val due = (amountDueText.toLongOrNull() ?: 0L).coerceIn(0L, 500000L)
                    val paid = (amountPaidText.toLongOrNull() ?: 0L).coerceIn(0L, 500000L)
                    onSubmit(
                        feeType,
                        billingMonth.ifBlank { defaultBillingMonth },
                        due,
                        paid,
                        paymentMethod,
                        transactionRef.trim(),
                        notes.trim()
                    )
                },
                modifier = Modifier.testTag("confirm_payment_button")
            ) { Text("Save Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminNotificationCenterDialog(
    allTenants: List<PgTenant>,
    preselectedTenant: PgTenant?,
    onDismiss: () -> Unit,
    onSend: (title: String, message: String, type: NotificationType, selectedTenants: List<PgTenant>?) -> Unit
) {
    var type by remember {
        mutableStateOf(if (preselectedTenant != null) NotificationType.MONTHLY_RENT else NotificationType.HOLIDAY)
    }
    var title by remember {
        mutableStateOf(
            if (preselectedTenant != null) "Fees Reminder - Divyanshi Girls PG"
            else "PG Chhutti Update"
        )
    }
    var message by remember {
        mutableStateOf(
            if (preselectedTenant != null) {
                "Hi ${preselectedTenant.studentName}, reminder for Room ${preselectedTenant.roomNumber} monthly rent of ₹${preselectedTenant.monthlyRent}."
            } else {
                "Dear students, PG holiday / notice update is scheduled. Please contact Warden for details."
            }
        )
    }
    var sendToAll by remember { mutableStateOf(preselectedTenant == null) }
    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            if (preselectedTenant != null) add(preselectedTenant.id)
        }
    }

    fun applyTemplate(nType: NotificationType) {
        type = nType
        when (nType) {
            NotificationType.HOLIDAY -> {
                title = "PG Chhutti Notice"
                message = "Dear students, please submit Leave Request before going home for holiday."
            }
            NotificationType.FOOD_MENU -> {
                title = "Aaj ka Special Menu"
                message = "Aaj ka Khana: Special Thali & Sweet Dish served in dining hall."
            }
            NotificationType.EVENT -> {
                title = "PG Function / Event"
                message = "All girls are invited to the PG cultural evening & dinner at 7:00 PM."
            }
            NotificationType.MONTHLY_RENT -> {
                title = "Fees Reminder"
                message = "Gentle reminder to pay your monthly PG rent before the 5th via UPI or Cash."
            }
            else -> {}
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Realtime Notification Center") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Quick Templates", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        NotificationType.HOLIDAY,
                        NotificationType.FOOD_MENU,
                        NotificationType.EVENT,
                        NotificationType.MONTHLY_RENT
                    ).forEach { opt ->
                        FilterChip(
                            selected = type == opt,
                            onClick = { applyTemplate(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message *") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Send to All Students", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = sendToAll, onCheckedChange = { sendToAll = it })
                }
                if (!sendToAll) {
                    Text("Select Students (${selectedIds.size} selected)", style = MaterialTheme.typography.labelMedium)
                    allTenants.forEach { t ->
                        val checked = selectedIds.contains(t.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedIds.add(t.id) else selectedIds.remove(t.id)
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${t.studentName} (Rm ${t.roomNumber})", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targets = if (sendToAll) null else allTenants.filter { selectedIds.contains(it.id) }
                    if (title.trim().length >= 2 && message.trim().length >= 2 && (targets == null || targets.isNotEmpty())) {
                        onSend(title.trim(), message.trim(), type, targets)
                    }
                },
                modifier = Modifier.testTag("send_alert_confirm_button")
            ) {
                Text(if (sendToAll) "Send to All" else "Send Selected")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
