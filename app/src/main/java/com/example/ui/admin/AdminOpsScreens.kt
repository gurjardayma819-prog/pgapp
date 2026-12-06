package com.example.ui.admin

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminLog
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.FoodMenuDay
import com.example.data.model.LeaveApprovalStatus
import com.example.data.model.LeaveRequest
import com.example.data.model.PgAnnouncement
import com.example.data.model.PgSettings
import com.example.data.model.UiState
import com.example.ui.components.ComplaintStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LeaveStatusPill

@Composable
fun AdminComplaintsScreen(
    complaintsState: UiState<List<Complaint>>,
    onUpdateComplaint: (Complaint, ComplaintStatus, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<ComplaintStatus?>(null) }
    var editingComplaint by remember { mutableStateOf<Complaint?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("All") }
            )
            ComplaintStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st.label) }
                )
            }
        }

        when (complaintsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                EmptyStateCard(Icons.Default.ReportProblem, "Unable to load complaints", complaintsState.message)
            }
            is UiState.Success -> {
                val filtered = complaintsState.data.filter { statusFilter == null || it.parsedStatus() == statusFilter }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.ReportProblem, "No complaints found", "Student complaints will show here in real time.")
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { item ->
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
                                        Column(Modifier.weight(1f)) {
                                            Text("${item.studentName} • Rm ${item.roomNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(item.parsedCategory().label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        ComplaintStatusPill(status = item.parsedStatus())
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                                    if (item.adminReply.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Reply: ${item.adminReply}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = { editingComplaint = item }) {
                                        Text("Update Status / Reply")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingComplaint?.let { target ->
        var nextStatus by remember { mutableStateOf(target.parsedStatus()) }
        var reply by remember { mutableStateOf(target.adminReply) }
        AlertDialog(
            onDismissRequest = { editingComplaint = null },
            title = { Text("Update Complaint • Rm ${target.roomNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(target.description, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ComplaintStatus.entries.forEach { st ->
                            FilterChip(selected = nextStatus == st, onClick = { nextStatus = st }, label = { Text(st.label) })
                        }
                    }
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        label = { Text("Reply to Student") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateComplaint(target, nextStatus, reply.trim())
                    editingComplaint = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingComplaint = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminNotificationCenterScreen(
    announcementsState: UiState<List<PgAnnouncement>>,
    onOpenBroadcastComposer: () -> Unit
) {
    val notices = (announcementsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Realtime Notification Center", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Send instant alerts with templates (PG Chhutti, Aaj ka Menu, Function/Event, Fees Reminder) to all students or selected girls.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenBroadcastComposer, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Compose & Send Alert")
                    }
                }
            }
        }
        item { Text("Recent PG Broadcasts", style = MaterialTheme.typography.titleMedium) }
        if (notices.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.Campaign, "No broadcasts sent yet", "Notices sent to all students appear here.")
            }
        } else {
            items(notices, key = { it.id }) { n ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(n.message, style = MaterialTheme.typography.bodyMedium)
                        Text(n.parsedType().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMenuEditorScreen(
    foodMenuState: UiState<List<FoodMenuDay>>,
    isBusy: Boolean,
    onSaveMenuDay: (day: String, breakfast: String, lunch: String, snacks: String, dinner: String) -> Unit
) {
    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
    var selectedDay by remember { mutableStateOf("MONDAY") }
    val menuMap = remember(foodMenuState) {
        ((foodMenuState as? UiState.Success)?.data ?: emptyList()).associateBy { it.dayOfWeek.uppercase() }
    }
    var breakfast by remember { mutableStateOf("") }
    var lunch by remember { mutableStateOf("") }
    var snacks by remember { mutableStateOf("") }
    var dinner by remember { mutableStateOf("") }

    LaunchedEffect(selectedDay, menuMap) {
        val current = menuMap[selectedDay]
        breakfast = current?.breakfast ?: "Poha / Paratha & Tea"
        lunch = current?.lunch ?: "Dal, Seasonal Sabzi, Roti, Rice"
        snacks = current?.snacks ?: "Tea & Biscuits / Samosa"
        dinner = current?.dinner ?: "Paneer / Dal, Roti, Rice & Salad"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Weekly Food Menu Editor", style = MaterialTheme.typography.titleLarge)
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            days.forEach { day ->
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(day.take(3)) }
                )
            }
        }
        OutlinedTextField(breakfast, { breakfast = it }, label = { Text("Breakfast (नाश्ता)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(lunch, { lunch = it }, label = { Text("Lunch (दोपहर का खाना)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(snacks, { snacks = it }, label = { Text("Evening Snacks (शाम का नाश्ता)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(dinner, { dinner = it }, label = { Text("Dinner (रात का खाना)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { onSaveMenuDay(selectedDay, breakfast.trim(), lunch.trim(), snacks.trim(), dinner.trim()) },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Save $selectedDay Menu")
        }
    }
}

@Composable
fun AdminLeaveRequestsScreen(
    leaveRequestsState: UiState<List<LeaveRequest>>,
    onUpdateLeave: (LeaveRequest, LeaveApprovalStatus, String) -> Unit
) {
    val requests = (leaveRequestsState as? UiState.Success)?.data ?: emptyList()

    if (leaveRequestsState is UiState.Loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (requests.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
            EmptyStateCard(Icons.Default.FlightTakeoff, "No Leave / Outing Requests", "Requests from students will appear here.")
        }
        return
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(requests, key = { it.id }) { req ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${req.studentName} • Rm ${req.roomNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${req.fromDate} → ${req.toDate}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        LeaveStatusPill(status = req.parsedStatus())
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(req.reason, style = MaterialTheme.typography.bodyMedium)
                    if (req.parsedStatus() == LeaveApprovalStatus.PENDING) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onUpdateLeave(req, LeaveApprovalStatus.APPROVED, "Approved by Warden") },
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onUpdateLeave(req, LeaveApprovalStatus.REJECTED, "Contact Warden") },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPgSettingsScreen(
    settingsState: UiState<PgSettings>,
    isBusy: Boolean,
    onSaveSettings: (PgSettings) -> Unit
) {
    val current = (settingsState as? UiState.Success)?.data ?: PgSettings()
    var pgName by remember(current) { mutableStateOf(current.pgName) }
    var address by remember(current) { mutableStateOf(current.pgAddress) }
    var wardenName by remember(current) { mutableStateOf(current.wardenName) }
    var wardenPhone by remember(current) { mutableStateOf(current.wardenPhone) }
    var upiId by remember(current) { mutableStateOf(current.upiId) }
    var roomsText by remember(current) { mutableStateOf(current.totalRooms.toString()) }
    var rentText by remember(current) { mutableStateOf(current.defaultMonthlyRent.toString()) }
    var entryText by remember(current) { mutableStateOf(current.defaultEntryFee.toString()) }
    var rulesText by remember(current) { mutableStateOf(current.pgRulesText) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("PG Settings & Rules", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(pgName, { pgName = it }, label = { Text("PG Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("PG Address") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(wardenName, { wardenName = it }, label = { Text("Warden Name") }, modifier = Modifier.weight(1f))
            OutlinedTextField(wardenPhone, { wardenPhone = it }, label = { Text("Warden Phone") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(upiId, { upiId = it }, label = { Text("Official PG UPI ID (for Fee Payments)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(roomsText, { roomsText = it.filter(Char::isDigit) }, label = { Text("Total Rooms") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            OutlinedTextField(rentText, { rentText = it.filter(Char::isDigit) }, label = { Text("Default Rent") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            OutlinedTextField(entryText, { entryText = it.filter(Char::isDigit) }, label = { Text("Default Entry") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        OutlinedTextField(rulesText, { rulesText = it }, label = { Text("PG Rules") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                onSaveSettings(
                    current.copy(
                        pgName = pgName.trim(),
                        pgAddress = address.trim(),
                        wardenName = wardenName.trim(),
                        wardenPhone = wardenPhone.trim(),
                        upiId = upiId.trim(),
                        totalRooms = (roomsText.toLongOrNull() ?: 20L).coerceIn(1L, 500L),
                        defaultMonthlyRent = (rentText.toLongOrNull() ?: 8500L).coerceIn(0L, 500000L),
                        defaultEntryFee = (entryText.toLongOrNull() ?: 2500L).coerceIn(0L, 500000L),
                        pgRulesText = rulesText.trim()
                    )
                )
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Save PG Settings")
        }
    }
}

@Composable
fun AdminLogsScreen(logsState: UiState<List<AdminLog>>) {
    val logs = (logsState as? UiState.Success)?.data ?: emptyList()
    if (logs.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
            EmptyStateCard(Icons.Default.History, "No Audit Logs Yet", "Admin operations are logged automatically.")
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(logs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(log.targetSummary, style = MaterialTheme.typography.bodyMedium)
                    Text("By: ${log.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
