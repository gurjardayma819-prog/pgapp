package com.example.ui.admin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FeeRecord
import com.example.data.model.FeeType
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.formatInr
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPending
import com.example.utils.PdfReportHelper

private enum class LedgerTypeFilter(val label: String) {
    ALL("All Fees"),
    MONTHLY_RENT("Monthly Rent"),
    ENTRY_FEE("Entry Fees"),
    PENDING_ONLY("Pending / Partial"),
    PAID_ONLY("Paid")
}

@Composable
fun AdminLedgerScreen(
    feeRecordsState: UiState<List<FeeRecord>>,
    currentBillingMonth: String
) {
    val context = LocalContext.current
    val copy = AppCopy.get(LocalAppLanguage.current)
    var filter by remember { mutableStateOf(LedgerTypeFilter.ALL) }

    val allRecords = (feeRecordsState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(allRecords, filter) {
        allRecords.filter { record ->
            when (filter) {
                LedgerTypeFilter.ALL -> true
                LedgerTypeFilter.MONTHLY_RENT -> record.parsedFeeType() == FeeType.MONTHLY_RENT
                LedgerTypeFilter.ENTRY_FEE -> record.parsedFeeType() == FeeType.ENTRY_FEE
                LedgerTypeFilter.PENDING_ONLY -> record.parsedPaymentStatus() != PaymentStatus.PAID
                LedgerTypeFilter.PAID_ONLY -> record.parsedPaymentStatus() == PaymentStatus.PAID
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = PdfReportHelper.writeAdminSummaryPdf(context, uri, filtered, currentBillingMonth)
            Toast.makeText(
                context,
                if (res.isSuccess) "Fee PDF report exported!" else "PDF export failed",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val res = PdfReportHelper.writeAdminCsvReport(context, uri, filtered)
            Toast.makeText(
                context,
                if (res.isSuccess) "Excel-compatible CSV exported!" else "CSV export failed",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedgerTypeFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option.label) }
                )
            }
        }

        // Export PDF & Excel CSV Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { pdfLauncher.launch("Divyanshi_PG_Report_$currentBillingMonth.pdf") },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(copy.exportPdf)
            }
            OutlinedButton(
                onClick = { csvLauncher.launch("Divyanshi_PG_Report_$currentBillingMonth.csv") },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(copy.exportExcel)
            }
        }

        when (feeRecordsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = "Unable to load ledger",
                        subtitle = feeRecordsState.message
                    )
                }
            }
            is UiState.Success -> {
                val totalCollected = filtered.sumOf { it.amountPaid }
                val totalPending = filtered.sumOf { it.balanceRemaining }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Collected (Filtered)", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatInr(totalCollected),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusPaid
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Balance Due", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatInr(totalPending),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusPending
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.ReceiptLong,
                            title = "No matching fee entries",
                            subtitle = "Payments and monthly rent invoices will appear here in real time."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { record ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${record.studentName} • Room ${record.roomNumber}", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${record.parsedFeeType().label} • ${record.billingMonth} • ${record.parsedPaymentMethod().label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        PaymentStatusPill(status = record.parsedPaymentStatus())
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Paid: ${formatInr(record.amountPaid)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = StatusPaid
                                        )
                                        Text(
                                            "Total: ${formatInr(record.amountDue)} • Due: ${formatInr(record.balanceRemaining)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (record.transactionRef.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Ref / UTR: ${record.transactionRef}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    if (record.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            record.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}
