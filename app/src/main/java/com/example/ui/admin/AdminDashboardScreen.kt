package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BedroomParent
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAnalyticsSummary
import com.example.data.model.FeeRecord
import com.example.data.model.UiState
import com.example.ui.components.CollectionDonutChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthlyIncomeBarChart
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPending
import com.example.ui.theme.TileAmber
import com.example.ui.theme.TileAmberBg
import com.example.ui.theme.TileIndigo
import com.example.ui.theme.TileIndigoBg
import com.example.ui.theme.TileRose
import com.example.ui.theme.TileRoseBg
import com.example.ui.theme.TileTeal
import com.example.ui.theme.TileTealBg

@Composable
fun AdminDashboardScreen(
    analytics: AdminAnalyticsSummary,
    currentBillingMonth: String,
    feeRecordsState: UiState<List<FeeRecord>>,
    isBusy: Boolean,
    onGenerateMonthlyRentAndNotify: () -> Unit,
    onAddStudentQuick: () -> Unit,
    onSendNoticeQuick: () -> Unit,
    onNavigateToMenu: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToResidents: () -> Unit,
    onNavigateToComplaints: () -> Unit
) {
    val palette = LocalThemePalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Total Income Hero Card adapting dynamically to chosen theme palette
        item {
            Card(shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(palette.secondary, palette.primary)))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DIVYANSHI GIRLS PG • INCOME", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.25f), contentColor = Color.White) {
                                Text("LIVE • $currentBillingMonth", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(formatInr(analytics.totalIncomeCollected), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HeroSubStat("This Month Paid", formatInr(analytics.currentMonthCollected), Modifier.weight(1f))
                            HeroSubStat("Pending Fees", formatInr(analytics.totalPendingDues), Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Colorful Quick Shortcuts Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminQuickTile(Icons.Default.PersonAdd, "Add Girl", TileRose, TileRoseBg, Modifier.weight(1f), onAddStudentQuick)
                AdminQuickTile(Icons.Default.Campaign, "Broadcast", TileIndigo, TileIndigoBg, Modifier.weight(1f), onSendNoticeQuick)
                AdminQuickTile(Icons.Default.RestaurantMenu, "Food Menu", TileAmber, TileAmberBg, Modifier.weight(1f), onNavigateToMenu)
                AdminQuickTile(Icons.Default.ReceiptLong, "Reports", TileTeal, TileTealBg, Modifier.weight(1f), onNavigateToFees)
            }
        }

        // KPI Row 1: Students, Total Rooms, Open Complaints
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(Icons.Default.People, "Students", "${analytics.activeStudentsCount}/${analytics.totalStudentsCount}", TileRose, TileRoseBg, Modifier.weight(1f))
                KpiMiniCard(Icons.Default.BedroomParent, "Rooms", "${analytics.totalRoomsCount}", TileIndigo, TileIndigoBg, Modifier.weight(1f))
                KpiMiniCard(Icons.Default.ReportProblem, "Open Issues", "${analytics.openComplaintsCount}", if (analytics.openComplaintsCount > 0) StatusPending else StatusPaid, if (analytics.openComplaintsCount > 0) TileRoseBg else TileTealBg, Modifier.weight(1f))
            }
        }

        // KPI Row 2: Entry Fees & Pending Leave Requests
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(Icons.Default.AccountBalanceWallet, "Entry In", formatInr(analytics.entryFeesCollected), StatusPaid, TileTealBg, Modifier.weight(1f))
                KpiMiniCard(Icons.Default.Payments, "Entry Due", formatInr(analytics.entryFeesPending), StatusPending, TileRoseBg, Modifier.weight(1f))
                KpiMiniCard(Icons.Default.FlightTakeoff, "Leaves", "${analytics.pendingLeavesCount}", StatusPartial, TileAmberBg, Modifier.weight(1f))
            }
        }

        // Monthly Auto-Bill & Notify CTA
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Monthly Rent & Reminder Batch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Generate $currentBillingMonth rent invoices for all active girls and notify pending dues.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGenerateMonthlyRentAndNotify,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_monthly_notify_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Generate & Notify All")
                    }
                }
            }
        }

        // Monthly Income Trend Chart
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("6-Month Income Analytics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(14.dp))
                    MonthlyIncomeBarChart(points = analytics.monthlyTrend)
                }
            }
        }

        // Collection Donut Breakdown
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("This Month Collection ($currentBillingMonth)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    CollectionDonutChart(
                        paidCount = analytics.paidCountThisMonth,
                        partialCount = analytics.partialCountThisMonth,
                        pendingCount = analytics.pendingCountThisMonth,
                        ratePercent = analytics.collectionRatePercent
                    )
                }
            }
        }

        // Recent Collection Feed
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Rent & Entry Fees", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row {
                    if (analytics.openComplaintsCount > 0) {
                        TextButton(onClick = onNavigateToComplaints) { Text("Issues (${analytics.openComplaintsCount})") }
                    }
                    TextButton(onClick = onNavigateToResidents) { Text("Students") }
                }
            }
        }

        when (feeRecordsState) {
            is UiState.Loading -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            is UiState.Error -> item { EmptyStateCard(Icons.Default.Payments, "Could not load fee ledger", feeRecordsState.message) }
            is UiState.Success -> {
                val recent = feeRecordsState.data.take(6)
                if (recent.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Payments, "No rent records yet", "Tap Add Girl above to allot a room & track fees.") }
                } else {
                    items(recent, key = { it.id }) { record ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${record.studentName} • Room ${record.roomNumber}", style = MaterialTheme.typography.titleMedium)
                                    Text("${record.parsedFeeType().label} • ${record.billingMonth}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${formatInr(record.amountPaid)} / ${formatInr(record.amountDue)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    PaymentStatusPill(status = record.parsedPaymentStatus())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Color.White.copy(alpha = 0.18f), shape = MaterialTheme.shapes.small, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminQuickTile(icon: ImageVector, label: String, fg: Color, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = bg, modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(fg), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun KpiMiniCard(icon: ImageVector, label: String, value: String, accent: Color, tintBg: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(tintBg), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
