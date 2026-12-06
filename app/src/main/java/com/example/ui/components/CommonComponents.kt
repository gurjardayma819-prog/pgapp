package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ComplaintStatus
import com.example.data.model.LeaveApprovalStatus
import com.example.data.model.MonthlyIncomePoint
import com.example.data.model.PaymentStatus
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusInProgressBg
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import java.text.NumberFormat
import java.util.Locale

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}

@Composable
fun ThemePickerDialog(
    currentPalette: AppThemePalette,
    isDarkTheme: Boolean,
    onSelectPalette: (AppThemePalette) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Choose Colorful Theme") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppThemePalette.entries.forEach { palette ->
                    val selected = palette == currentPalette
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) palette.lightPrimaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) palette.primary else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectPalette(palette) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = palette.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(0xFF23182B) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.primary)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = isDarkTheme, onCheckedChange = { onToggleDarkTheme() })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> StatusPaidBg to StatusPaid
        PaymentStatus.PARTIAL -> StatusPartialBg to StatusPartial
        PaymentStatus.PENDING, PaymentStatus.OVERDUE -> StatusPendingBg to StatusPending
    }
    StatusPill(text = status.label.uppercase(), containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun ComplaintStatusPill(status: ComplaintStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ComplaintStatus.RESOLVED -> StatusPaidBg to StatusPaid
        ComplaintStatus.IN_PROGRESS -> StatusInProgressBg to StatusInProgress
        ComplaintStatus.PENDING -> StatusPendingBg to StatusPending
    }
    StatusPill(text = status.label.uppercase(), containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun LeaveStatusPill(status: LeaveApprovalStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        LeaveApprovalStatus.APPROVED -> StatusPaidBg to StatusPaid
        LeaveApprovalStatus.PENDING -> StatusPartialBg to StatusPartial
        LeaveApprovalStatus.REJECTED -> StatusPendingBg to StatusPending
    }
    StatusPill(text = status.label.uppercase(), containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun MonthlyIncomeBarChart(
    points: List<MonthlyIncomePoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = (points.maxOfOrNull { it.collectedAmount + it.pendingAmount } ?: 0L).coerceAtLeast(1000L)
    val paidColor = MaterialTheme.colorScheme.primary
    val pendingColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = paidColor, label = "Collected")
            LegendDot(color = pendingColor, label = "Pending")
        }
        Spacer(Modifier.height(14.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
            if (points.isEmpty()) return@Canvas
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())
            val chartHeight = size.height - 8.dp.toPx()

            points.forEachIndexed { index, point ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )

                val total = (point.collectedAmount + point.pendingAmount).toFloat()
                if (total > 0f) {
                    val totalHeight = (total / maxVal.toFloat()) * chartHeight
                    val collectedHeight = (point.collectedAmount.toFloat() / maxVal.toFloat()) * chartHeight

                    drawRoundRect(
                        color = pendingColor,
                        topLeft = Offset(left, chartHeight - totalHeight),
                        size = Size(barWidth, totalHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )

                    if (collectedHeight > 0f) {
                        drawRoundRect(
                            color = paidColor,
                            topLeft = Offset(left, chartHeight - collectedHeight),
                            size = Size(barWidth, collectedHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CollectionDonutChart(
    paidCount: Int,
    partialCount: Int,
    pendingCount: Int,
    ratePercent: Int,
    modifier: Modifier = Modifier
) {
    val total = (paidCount + partialCount + pendingCount).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
            Canvas(modifier = Modifier.size(104.dp)) {
                val strokeWidth = 13.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (paidCount + partialCount + pendingCount > 0) {
                    var start = -90f
                    val paidSweep = (paidCount.toFloat() / total) * 360f
                    val partialSweep = (partialCount.toFloat() / total) * 360f
                    val pendingSweep = (pendingCount.toFloat() / total) * 360f

                    if (paidSweep > 0f) {
                        drawArc(StatusPaid, start, paidSweep, false, topLeft, arcSize, style = Stroke(strokeWidth))
                        start += paidSweep
                    }
                    if (partialSweep > 0f) {
                        drawArc(StatusPartial, start, partialSweep, false, topLeft, arcSize, style = Stroke(strokeWidth))
                        start += partialSweep
                    }
                    if (pendingSweep > 0f) {
                        drawArc(StatusPending, start, pendingSweep, false, topLeft, arcSize, style = Stroke(strokeWidth))
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$ratePercent%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LegendCountRow(StatusPaid, "Paid Full", paidCount)
            LegendCountRow(StatusPartial, "Partial Paid", partialCount)
            LegendCountRow(StatusPending, "Pending / Due", pendingCount)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendCountRow(color: Color, label: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text("$label: $count", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
