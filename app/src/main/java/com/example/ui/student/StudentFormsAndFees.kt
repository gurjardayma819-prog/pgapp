package com.example.ui.student

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalThemePalette
import com.example.data.model.Complaint
import com.example.data.model.ComplaintCategory
import com.example.data.model.FeeRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.components.ComplaintStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.formatInr
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.LocalAppLanguage
import com.example.utils.CryptoUtils
import com.example.utils.PdfReportHelper

@Composable
fun StudentFeesTab(
    feeRecordsState: UiState<List<FeeRecord>>,
    settings: PgSettings,
    onSubmitPaymentRef: (recordId: String, method: PaymentMethod, ref: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val copy = AppCopy.get(LocalAppLanguage.current)
    val palette = LocalThemePalette.current
    var payTarget by remember { mutableStateOf<FeeRecord?>(null) }
    var receiptTarget by remember { mutableStateOf<FeeRecord?>(null) }

    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val rec = receiptTarget
        if (uri != null && rec != null) {
            val res = PdfReportHelper.writeFeeReceiptPdf(context, uri, rec)
            Toast.makeText(
                context,
                if (res.isSuccess) "PDF Receipt saved!" else "Failed to save PDF",
                Toast.LENGTH_SHORT
            ).show()
        }
        receiptTarget = null
    }

    when (feeRecordsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.padding(16.dp)) {
            EmptyStateCard(Icons.Default.ReceiptLong, "Unable to load fees", feeRecordsState.message)
        }
        is UiState.Success -> {
            if (feeRecordsState.data.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = "No Fee Invoices Yet",
                        subtitle = "Monthly PG rent & entry fee invoices will appear here once generated by Admin."
                    )
                }
            } else {
                val totalPaid = feeRecordsState.data.sumOf { it.amountPaid }
                val totalDue = feeRecordsState.data.sumOf { it.balanceRemaining }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Total Paid", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                                        Text(formatInr(totalPaid), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Pending Balance", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                                        Text(formatInr(totalDue), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    items(feeRecordsState.data, key = { it.id }) { record ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${record.parsedFeeType().label} • ${record.billingMonth}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Paid: ${formatInr(record.amountPaid)} / ${formatInr(record.amountDue)}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (record.balanceRemaining > 0L) {
                                            Text(
                                                text = "Balance Due: ${formatInr(record.balanceRemaining)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        if (record.transactionRef.isNotBlank()) {
                                            Text(
                                                text = "Ref: ${record.transactionRef} (${record.parsedPaymentMethod().label})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    PaymentStatusPill(status = record.parsedPaymentStatus())
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (record.parsedPaymentStatus() != PaymentStatus.PAID && record.balanceRemaining > 0L) {
                                        Button(
                                            onClick = { payTarget = record },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(copy.payOnlineUpi)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            receiptTarget = record
                                            pdfCreateLauncher.launch("DivyanshiPG_Receipt_${record.billingMonth}.pdf")
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(copy.downloadReceipt)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    payTarget?.let { record ->
        var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }
        var refCode by remember { mutableStateOf(record.transactionRef) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { payTarget = null },
            title = { Text("Online Fee Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pay ${formatInr(record.balanceRemaining)} for ${record.billingMonth}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "PG UPI ID: ${settings.upiId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.UPI, PaymentMethod.CARD, PaymentMethod.NETBANKING).forEach { m ->
                            FilterChip(
                                selected = selectedMethod == m,
                                onClick = { selectedMethod = m },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val upiUri = Uri.parse(
                                "upi://pay?pa=${Uri.encode(settings.upiId)}&pn=${Uri.encode(settings.pgName)}&am=${record.balanceRemaining}&cu=INR&tn=${Uri.encode("PG Fee ${record.billingMonth}")}"
                            )
                            val intent = Intent(Intent.ACTION_VIEW, upiUri)
                            runCatching { context.startActivity(intent) }.onFailure {
                                Toast.makeText(context, "No UPI app installed. Enter UTR/Ref below after paying.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open UPI App (GPay / PhonePe / Paytm)")
                    }
                    OutlinedTextField(
                        value = refCode,
                        onValueChange = { refCode = it },
                        label = { Text("Transaction / UTR Reference ID *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (refCode.trim().isNotEmpty()) {
                            onSubmitPaymentRef(record.id, selectedMethod, refCode, note)
                            payTarget = null
                        }
                    }
                ) {
                    Text("Submit Reference")
                }
            },
            dismissButton = {
                TextButton(onClick = { payTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun StudentComplaintsTab(
    tenant: PgTenant?,
    complaintsState: UiState<List<Complaint>>,
    onSubmitComplaint: (PgTenant, ComplaintCategory, String, String) -> Unit
) {
    val copy = AppCopy.get(LocalAppLanguage.current)
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        when (complaintsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                EmptyStateCard(Icons.Default.ReportProblem, "Failed to load complaints", complaintsState.message)
            }
            is UiState.Success -> {
                if (complaintsState.data.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.ReportProblem,
                            title = "No Complaints Raised",
                            subtitle = "Need help with Food, Water, WiFi, Cleaning, or Room? Tap + to raise a ticket."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(complaintsState.data, key = { it.id }) { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.parsedCategory().label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ComplaintStatusPill(status = item.parsedStatus())
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(text = item.description, style = MaterialTheme.typography.bodyLarge)
                                    if (item.photoUri.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Photo attached",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (item.adminReply.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Admin Reply: ${item.adminReply}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (tenant != null) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_complaint_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = copy.submitComplaint)
            }
        }
    }

    if (showCreateDialog && tenant != null) {
        var category by remember { mutableStateOf(ComplaintCategory.ROOM) }
        var desc by remember { mutableStateOf("") }
        var photoUri by remember { mutableStateOf("") }

        val picker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) photoUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(copy.submitComplaint) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ComplaintCategory.entries.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Describe Issue *") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUri.isBlank()) "Attach Photo (Optional)" else "Photo Selected ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (desc.trim().length >= 3) {
                            onSubmitComplaint(tenant, category, desc, photoUri)
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun StudentProfileTab(
    session: UserSession,
    tenant: PgTenant?,
    isBusy: Boolean,
    openInEditModeInitially: Boolean,
    onSaveKyc: (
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
    ) -> Unit
) {
    var editing by remember(tenant, openInEditModeInitially) {
        mutableStateOf(tenant == null || openInEditModeInitially)
    }

    var fullName by remember(tenant) { mutableStateOf(tenant?.studentName ?: session.displayName) }
    var fatherName by remember(tenant) { mutableStateOf(tenant?.fatherName ?: "") }
    var motherName by remember(tenant) { mutableStateOf(tenant?.motherName ?: "") }
    var phone by remember(tenant) { mutableStateOf(tenant?.phone ?: "") }
    var parentPhone by remember(tenant) { mutableStateOf(tenant?.parentPhone ?: "") }
    var address by remember(tenant) { mutableStateOf(tenant?.permanentAddress ?: "") }
    var cityState by remember(tenant) { mutableStateOf(tenant?.homeCityState ?: "") }
    var institute by remember(tenant) { mutableStateOf(tenant?.instituteOrCompany ?: "") }
    var rawAadhaar by remember(tenant) { mutableStateOf("") }
    var aadhaarPhotoUri by remember(tenant) { mutableStateOf(tenant?.aadhaarPhotoUri ?: "") }
    var passportPhotoUri by remember(tenant) { mutableStateOf(tenant?.passportPhotoUri ?: "") }
    var emergency by remember(tenant) { mutableStateOf(tenant?.emergencyContact ?: "") }
    var preferredRoom by remember(tenant) { mutableStateOf(tenant?.roomNumber ?: "") }
    var joiningDate by remember(tenant) { mutableStateOf(tenant?.joiningDate ?: "") }

    val aadhaarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) aadhaarPhotoUri = uri.toString() }

    val passportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) passportPhotoUri = uri.toString() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (tenant == null) "New Student Entry Form" else "Student KYC Profile",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = session.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (tenant != null && !editing) {
                OutlinedButton(onClick = { editing = true }) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }

        if (!editing && tenant != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileLine("Full Name", tenant.studentName)
                    ProfileLine("Father's Name", tenant.fatherName)
                    ProfileLine("Mother's Name", tenant.motherName)
                    ProfileLine("Phone", tenant.phone)
                    ProfileLine("Parent's Phone", tenant.parentPhone)
                    ProfileLine("Permanent Address", tenant.permanentAddress)
                    ProfileLine("Home City / State", tenant.homeCityState)
                    ProfileLine("College / Company", tenant.instituteOrCompany)
                    ProfileLine("Aadhaar (AES-256 Encrypted)", CryptoUtils.formatMaskedAadhaar(tenant.aadhaarLast4))
                    ProfileLine("Aadhaar Photo", if (tenant.aadhaarPhotoUri.isNotBlank()) "Uploaded ✓" else "Pending")
                    ProfileLine("Passport Photo", if (tenant.passportPhotoUri.isNotBlank()) "Uploaded ✓" else "Pending")
                    ProfileLine("Room / Bed", "${tenant.roomNumber} • ${tenant.bedLabel}")
                    ProfileLine("Joining Date", tenant.joiningDate)
                    ProfileLine("Emergency Contact", tenant.emergencyContact)
                }
            }
        } else {
            OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(fatherName, { fatherName = it }, label = { Text("Father's Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(motherName, { motherName = it }, label = { Text("Mother's Name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    phone, { phone = it },
                    label = { Text("Phone *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    parentPhone, { parentPhone = it },
                    label = { Text("Parent Phone *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(address, { address = it }, label = { Text("Permanent Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(cityState, { cityState = it }, label = { Text("Home City / State") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(institute, { institute = it }, label = { Text("College / Coaching / Company") }, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(
                value = rawAadhaar,
                onValueChange = { rawAadhaar = it.filter(Char::isDigit).take(12) },
                label = {
                    Text(
                        if (tenant?.aadhaarLast4?.isNotBlank() == true)
                            "Aadhaar (${CryptoUtils.formatMaskedAadhaar(tenant.aadhaarLast4)} - enter to update)"
                        else "Aadhaar Number (12 digits, encrypted)"
                    )
                },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { aadhaarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (aadhaarPhotoUri.isBlank()) "Aadhaar Photo" else "Aadhaar ✓")
                }
                OutlinedButton(
                    onClick = { passportPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (passportPhotoUri.isBlank()) "Passport Photo" else "Passport ✓")
                }
            }

            if (tenant == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(preferredRoom, { preferredRoom = it }, label = { Text("Preferred Room") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(joiningDate, { joiningDate = it }, label = { Text("Joining (YYYY-MM-DD)") }, modifier = Modifier.weight(1f))
                }
            }
            OutlinedTextField(emergency, { emergency = it }, label = { Text("Emergency Contact") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    if (fullName.trim().length >= 2) {
                        onSaveKyc(
                            fullName, fatherName, motherName, phone, parentPhone,
                            address, cityState, institute, rawAadhaar,
                            aadhaarPhotoUri, passportPhotoUri, emergency,
                            preferredRoom, joiningDate
                        )
                        editing = false
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_student_kyc_button")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(if (tenant == null) "Submit Registration" else "Save Profile Changes")
            }
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.55f)
        )
    }
}
