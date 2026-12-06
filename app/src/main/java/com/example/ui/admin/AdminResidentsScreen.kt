package com.example.ui.admin

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.PaymentStatus
import com.example.data.model.PgTenant
import com.example.data.model.ResidenceStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.PinkPrimary
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.utils.CryptoUtils

private enum class ResidentFilter(val label: String) {
    ALL("All"),
    RENT_PENDING("Rent Due"),
    ENTRY_PENDING("Entry Due"),
    PAID("Paid"),
    VACATED("Checked Out")
}

@Composable
fun AdminResidentsScreen(
    tenantsState: UiState<List<PgTenant>>,
    feeRecordsState: UiState<List<FeeRecord>>,
    currentBillingMonth: String,
    onAddTenantClick: () -> Unit,
    onViewKycClick: (PgTenant) -> Unit,
    onEditTenantClick: (PgTenant) -> Unit,
    onDeleteTenantClick: (PgTenant) -> Unit,
    onRecordPaymentClick: (PgTenant, FeeType) -> Unit,
    onSendAlertClick: (PgTenant) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ResidentFilter.ALL) }

    val records = (feeRecordsState as? UiState.Success)?.data ?: emptyList()
    val monthRentByTenant = remember(records, currentBillingMonth) {
        records.filter {
            it.parsedFeeType() == FeeType.MONTHLY_RENT && it.billingMonth == currentBillingMonth
        }.associateBy { it.tenantId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search student name, room, phone, or email") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("residents_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResidentFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            when (tenantsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.PersonAdd,
                            title = "Failed to load students",
                            subtitle = tenantsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = tenantsState.data.filter { tenant ->
                        val matchesSearch = searchQuery.isBlank() ||
                            tenant.studentName.contains(searchQuery, ignoreCase = true) ||
                            tenant.roomNumber.contains(searchQuery, ignoreCase = true) ||
                            tenant.phone.contains(searchQuery, ignoreCase = true) ||
                            tenant.studentEmail.contains(searchQuery, ignoreCase = true)

                        val monthRecord = monthRentByTenant[tenant.id]
                        val monthStatus = monthRecord?.parsedPaymentStatus() ?: PaymentStatus.PENDING

                        val matchesFilter = when (activeFilter) {
                            ResidentFilter.ALL -> tenant.parsedStatus() != ResidenceStatus.VACATED
                            ResidentFilter.RENT_PENDING -> tenant.parsedStatus() != ResidenceStatus.VACATED && monthStatus != PaymentStatus.PAID
                            ResidentFilter.ENTRY_PENDING -> tenant.entryFee > 0L && !tenant.entryFeePaid
                            ResidentFilter.PAID -> monthStatus == PaymentStatus.PAID
                            ResidentFilter.VACATED -> tenant.parsedStatus() == ResidenceStatus.VACATED
                        }
                        matchesSearch && matchesFilter
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.PersonAdd,
                                title = "No PG students found",
                                subtitle = "Tap + to add a student, allot a room, and track KYC & rent."
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { tenant ->
                                val monthRecord = monthRentByTenant[tenant.id]
                                val monthStatus = monthRecord?.parsedPaymentStatus() ?: PaymentStatus.PENDING
                                val paidThisMonth = monthRecord?.amountPaid ?: 0L

                                ResidentCard(
                                    tenant = tenant,
                                    currentBillingMonth = currentBillingMonth,
                                    monthStatus = monthStatus,
                                    paidThisMonth = paidThisMonth,
                                    onViewKyc = { onViewKycClick(tenant) },
                                    onEdit = { onEditTenantClick(tenant) },
                                    onDelete = { onDeleteTenantClick(tenant) },
                                    onRecordRent = { onRecordPaymentClick(tenant, FeeType.MONTHLY_RENT) },
                                    onRecordEntryFee = { onRecordPaymentClick(tenant, FeeType.ENTRY_FEE) },
                                    onSendAlert = { onSendAlertClick(tenant) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddTenantClick,
            containerColor = PinkPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_tenant_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add PG Student")
        }
    }
}

@Composable
private fun ResidentCard(
    tenant: PgTenant,
    currentBillingMonth: String,
    monthStatus: PaymentStatus,
    paidThisMonth: Long,
    onViewKyc: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRecordRent: () -> Unit,
    onRecordEntryFee: () -> Unit,
    onSendAlert: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().clickable { onViewKyc() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tenant.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Room ${tenant.roomNumber}${if (tenant.bedLabel.isNotBlank()) " • ${tenant.bedLabel}" else ""} • ${tenant.parsedStatus().label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${tenant.studentEmail}${if (tenant.phone.isNotBlank()) " • ${tenant.phone}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tenant.aadhaarLast4.isNotBlank()) {
                        Text(
                            "Aadhaar: ${CryptoUtils.formatMaskedAadhaar(tenant.aadhaarLast4)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row {
                    IconButton(onClick = onViewKyc, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Badge, contentDescription = "View KYC", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit student")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete student", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Rent ($currentBillingMonth)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${formatInr(paidThisMonth)} / ${formatInr(tenant.monthlyRent)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                PaymentStatusPill(status = monthStatus)
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Entry Fee: ${formatInr(tenant.entryFee)} • Due Day ${tenant.dueDayOfMonth}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = if (tenant.entryFee == 0L || tenant.entryFeePaid) "ENTRY PAID" else "ENTRY DUE",
                    containerColor = if (tenant.entryFee == 0L || tenant.entryFeePaid) StatusPaidBg else StatusPendingBg,
                    contentColor = if (tenant.entryFee == 0L || tenant.entryFeePaid) StatusPaid else StatusPending
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRecordRent,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("record_rent_button_${tenant.id}")
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pay Rent")
                }
                if (tenant.entryFee > 0L && !tenant.entryFeePaid) {
                    OutlinedButton(onClick = onRecordEntryFee, modifier = Modifier.height(48.dp)) {
                        Text("Entry Fee")
                    }
                }
                OutlinedButton(onClick = onSendAlert, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = "Send reminder", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
