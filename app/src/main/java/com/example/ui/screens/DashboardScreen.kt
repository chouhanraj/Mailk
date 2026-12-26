package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Customer
import com.example.data.CustomerMonthlySummary
import com.example.data.MilkShift
import com.example.data.MonthlyOverview
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.LedgerCard
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.MetricPillTile
import com.example.ui.components.QuickActionTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DairyEmerald
import com.example.ui.theme.DairyEmeraldContainer
import com.example.ui.theme.DairySaffron
import com.example.ui.theme.DairySaffronContainer
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.MorningSky
import com.example.ui.theme.MorningSkyContainer
import com.example.util.BillShareUtils
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot

@Composable
fun DashboardScreen(
    data: DairyDataSnapshot,
    overview: MonthlyOverview,
    todayDateKey: String,
    todayRate: Double,
    onGoToEntry: () -> Unit,
    onGoToCustomers: () -> Unit,
    onOpenCustomer: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    onRecordPaymentClick: (Customer?) -> Unit,
    onEditRateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val todayEntries = data.entries.filter { it.dateKey == todayDateKey }
    val todayMorning = todayEntries.filter { it.parsedShift == MilkShift.MORNING }.sumOf { it.liters }
    val todayEvening = todayEntries.filter { it.parsedShift == MilkShift.EVENING }.sumOf { it.liters }
    val todayTotal = todayMorning + todayEvening
    val todayAmount = todayEntries.sumOf { it.amount }

    val topPending = overview.customerSummaries
        .filter { it.allTimePending > 0.5 }
        .sortedByDescending { it.allTimePending }
        .take(5)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Morning Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    LocalArtworkImage(
                        resId = R.drawable.img_dashboard_morning,
                        contentDescription = "Morning dairy banner",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD90A3D24),
                                        Color(0x800F5132),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = data.settings.dairyName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = FormatUtils.formatDisplayDate(todayDateKey),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            Surface(
                                onClick = onEditRateClick,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.testTag("dashboard_rate_chip"),
                            ) {
                                Text(
                                    text = "${FormatUtils.formatRupees(todayRate)}/L",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = strings.todayMilk,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = FormatUtils.formatLiters(todayTotal),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatRupees(todayAmount),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFDE68A),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ShiftTinyPill(
                                        icon = Icons.Default.WbSunny,
                                        text = FormatUtils.formatLiters(todayMorning),
                                    )
                                    ShiftTinyPill(
                                        icon = Icons.Default.NightsStay,
                                        text = FormatUtils.formatLiters(todayEvening),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // KPI Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPillTile(
                            label = strings.totalCustomers,
                            value = data.customers.count { it.active }.toString(),
                            icon = Icons.Default.Groups,
                            tintColor = MorningSky,
                            tintBg = MorningSkyContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MetricPillTile(
                            label = strings.monthlyBill,
                            value = FormatUtils.formatRupees(overview.totalBilled),
                            icon = Icons.Default.ReceiptLong,
                            tintColor = DairyEmerald,
                            tintBg = DairyEmeraldContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPillTile(
                            label = strings.collectedAmount,
                            value = FormatUtils.formatRupees(overview.totalPaid),
                            icon = Icons.Default.AccountBalanceWallet,
                            tintColor = DairySaffron,
                            tintBg = DairySaffronContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MetricPillTile(
                            label = strings.pendingAmount,
                            value = FormatUtils.formatRupees(overview.totalPending.coerceAtLeast(0.0)),
                            icon = Icons.Default.LocalDrink,
                            tintColor = if (overview.totalPending > 0.5) DueRed else DairyEmerald,
                            tintBg = if (overview.totalPending > 0.5) DueRedContainer else DairyEmeraldContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Quick Actions
            item {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(
                        title = strings.dailyEntry,
                        icon = Icons.Default.EditNote,
                        tint = DairyEmerald,
                        bg = DairyEmeraldContainer,
                        onClick = onGoToEntry,
                        testTag = "quick_daily_entry",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = strings.addCustomer,
                        icon = Icons.Default.PersonAdd,
                        tint = MorningSky,
                        bg = MorningSkyContainer,
                        onClick = onAddCustomerClick,
                        testTag = "quick_add_customer",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(
                        title = strings.recordPayment,
                        icon = Icons.Default.Payments,
                        tint = DairySaffron,
                        bg = DairySaffronContainer,
                        onClick = { onRecordPaymentClick(null) },
                        testTag = "quick_record_payment",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = strings.changeRate,
                        icon = Icons.Default.AddCircle,
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onEditRateClick,
                        testTag = "quick_edit_rate",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Top Pending Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.topPending,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (data.customers.isNotEmpty()) {
                        TextButton(onClick = onGoToCustomers) {
                            Text(strings.viewAll)
                        }
                    }
                }
            }

            if (data.customers.isEmpty()) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LocalArtworkImage(
                                resId = R.drawable.img_empty_customers,
                                contentDescription = "Empty dairy ledger",
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(RoundedCornerShape(20.dp)),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = strings.noCustomersTitle,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.noCustomersHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onAddCustomerClick,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("empty_add_customer_button"),
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(strings.addCustomer)
                            }
                        }
                    }
                }
            } else if (topPending.isEmpty()) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusBadge(
                                text = "ALL CLEAR ✓",
                                textColor = DairyEmerald,
                                backgroundColor = DairyEmeraldContainer,
                            )
                            Text(
                                text = "No pending dues right now! कोई बकाया नहीं है।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(topPending, key = { it.customer.id }) { summary ->
                    PendingCustomerRow(
                        summary = summary,
                        onOpen = { onOpenCustomer(summary.customer.id) },
                        onPay = { onRecordPaymentClick(summary.customer) },
                        onWhatsApp = {
                            val msg = strings.buildWhatsAppMessage(
                                dairyName = data.settings.dairyName,
                                customerName = summary.customer.name,
                                monthLabel = FormatUtils.formatDisplayMonth(overview.monthKey),
                                totalLiters = summary.totalLiters,
                                monthBill = summary.totalBilled,
                                previousBalance = summary.previousBalance,
                                monthPaid = summary.totalPaid,
                                finalBalance = summary.finalBalance,
                                upiId = data.settings.upiId,
                            )
                            BillShareUtils.shareOnWhatsApp(context, summary.customer.phone, msg)
                        },
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ShiftTinyPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun PendingCustomerRow(
    summary: CustomerMonthlySummary,
    onOpen: () -> Unit,
    onPay: () -> Unit,
    onWhatsApp: () -> Unit,
) {
    LedgerCard(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_customer_${summary.customer.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CustomerAvatar(name = summary.customer.name)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.customer.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Due: ${FormatUtils.formatRupees(summary.allTimePending)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DueRed,
                )
            }
            IconButton(onClick = onPay) {
                Icon(
                    Icons.Default.Payments,
                    contentDescription = "Record payment",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onWhatsApp) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "Share WhatsApp bill",
                    tint = DairyEmerald,
                )
            }
        }
    }
}
