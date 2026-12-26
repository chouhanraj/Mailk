package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MonthlyOverview
import com.example.ui.components.LedgerCard
import com.example.ui.components.MonthNavigatorBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DairyEmerald
import com.example.ui.theme.DairyEmeraldContainer
import com.example.ui.theme.DairySaffron
import com.example.ui.theme.DairySaffronContainer
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.MorningSky
import com.example.util.BillShareUtils
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot

@Composable
fun ReportsScreen(
    data: DairyDataSnapshot,
    overview: MonthlyOverview,
    monthKey: String,
    onShiftMonth: (Int) -> Unit,
    onOpenCustomer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val monthPayments = data.payments
        .filter { it.monthKey == monthKey }
        .sortedByDescending { it.dateKey }
        .take(10)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                MonthNavigatorBar(
                    monthKey = monthKey,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) },
                )
            }

            // Financial Summary Chart Card
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = strings.monthlyReport,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ReportStat(strings.totalLiters, FormatUtils.formatLiters(overview.totalLiters))
                            ReportStat(strings.monthlyBill, FormatUtils.formatRupees(overview.totalBilled), DairyEmerald)
                            ReportStat(strings.collectedAmount, FormatUtils.formatRupees(overview.totalPaid), DairySaffron)
                        }

                        val totalRatioDenom = overview.totalBilled.coerceAtLeast(overview.totalPaid).coerceAtLeast(1.0)
                        val collectedFraction = (overview.totalPaid / totalRatioDenom).toFloat().coerceIn(0f, 1f)
                        SplitBarChart(
                            primaryFraction = collectedFraction,
                            primaryColor = DairyEmerald,
                            secondaryColor = DueRed.copy(alpha = 0.75f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LegendDot("Collected", DairyEmerald)
                            LegendDot("Pending (${FormatUtils.formatRupees(overview.totalPending.coerceAtLeast(0.0))})", DueRed)
                        }
                    }
                }
            }

            // Morning vs Evening Split & Payment Methods
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LedgerCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Milk Split", style = MaterialTheme.typography.labelLarge)
                            val totalM = overview.totalLiters.coerceAtLeast(0.01)
                            val mFrac = (overview.morningLiters / totalM).toFloat().coerceIn(0f, 1f)
                            SplitBarChart(
                                primaryFraction = mFrac,
                                primaryColor = MorningSky,
                                secondaryColor = DairySaffron,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp),
                            )
                            Text(
                                "M: ${FormatUtils.formatLiters(overview.morningLiters)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningSky,
                            )
                            Text(
                                "E: ${FormatUtils.formatLiters(overview.eveningLiters)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DairySaffron,
                            )
                        }
                    }

                    LedgerCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Payments", style = MaterialTheme.typography.labelLarge)
                            PaymentMethodRow("Cash", overview.cashCollected)
                            PaymentMethodRow("UPI", overview.upiCollected)
                            PaymentMethodRow("Bank", overview.bankCollected)
                            PaymentMethodRow("Other", overview.otherCollected)
                        }
                    }
                }
            }

            // Customer-wise Monthly Bills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Customer Bills • ग्राहकों के बिल",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (overview.customerSummaries.isNotEmpty()) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                val csv = BillShareUtils.exportMonthlyReportCsv(context, overview)
                                BillShareUtils.shareFile(
                                    context,
                                    csv,
                                    "text/csv",
                                    "MilkLedger Report ${overview.monthKey}",
                                )
                            },
                            modifier = Modifier.testTag("export_csv_button"),
                        ) {
                            Text("Export CSV")
                        }
                    }
                }
            }

            if (overview.customerSummaries.isEmpty()) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Add customers and daily entries to generate monthly bills.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(overview.customerSummaries, key = { it.customer.id }) { summary ->
                    LedgerCard(
                        onClick = { onOpenCustomer(summary.customer.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    summary.customer.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    "${FormatUtils.formatLiters(summary.totalLiters)} • Bill ${FormatUtils.formatRupees(summary.totalBilled)} • Paid ${FormatUtils.formatRupees(summary.totalPaid)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                val badge = when {
                                    summary.finalBalance > 0.5 -> "Balance ${FormatUtils.formatRupees(summary.finalBalance)}"
                                    summary.finalBalance < -0.5 -> "Advance ${FormatUtils.formatRupees(-summary.finalBalance)}"
                                    else -> "Settled ✓"
                                }
                                StatusBadge(
                                    text = badge,
                                    textColor = if (summary.finalBalance > 0.5) DueRed else DairyEmerald,
                                    backgroundColor = if (summary.finalBalance > 0.5) DueRedContainer else DairyEmeraldContainer,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cEntries = data.entries.filter {
                                        it.customerId == summary.customer.id && it.monthKey == monthKey
                                    }
                                    val cPayments = data.payments.filter {
                                        it.customerId == summary.customer.id && it.monthKey == monthKey
                                    }
                                    val pdf = BillShareUtils.generateMonthlyPdf(
                                        context, data.settings, summary, cEntries, cPayments
                                    )
                                    BillShareUtils.sharePdfInvoice(context, pdf, summary.customer.name)
                                },
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "Share PDF", tint = DairySaffron)
                            }
                            IconButton(
                                onClick = {
                                    val msg = strings.buildWhatsAppMessage(
                                        dairyName = data.settings.dairyName,
                                        customerName = summary.customer.name,
                                        monthLabel = FormatUtils.formatDisplayMonth(monthKey),
                                        totalLiters = summary.totalLiters,
                                        monthBill = summary.totalBilled,
                                        previousBalance = summary.previousBalance,
                                        monthPaid = summary.totalPaid,
                                        finalBalance = summary.finalBalance,
                                        upiId = data.settings.upiId,
                                    )
                                    BillShareUtils.shareOnWhatsApp(context, summary.customer.phone, msg)
                                },
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "WhatsApp bill", tint = DairyEmerald)
                            }
                        }
                    }
                }
            }

            // Recent Payments
            if (monthPayments.isNotEmpty()) {
                item {
                    Text(
                        text = strings.paymentHistory,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(monthPayments, key = { it.id }) { pay ->
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusBadge(
                                text = pay.method,
                                textColor = DairySaffron,
                                backgroundColor = DairySaffronContainer,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.customerName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    FormatUtils.formatDisplayDate(pay.dateKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                FormatUtils.formatRupees(pay.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = DairyEmerald,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReportStat(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
private fun SplitBarChart(
    primaryFraction: Float,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(8.dp))) {
        val w = size.width
        val h = size.height
        val pW = w * primaryFraction.coerceIn(0f, 1f)
        drawRoundRect(
            color = secondaryColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f),
        )
        if (pW > 0f) {
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset.Zero,
                size = Size(pW, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PaymentMethodRow(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(FormatUtils.formatRupees(amount), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}
