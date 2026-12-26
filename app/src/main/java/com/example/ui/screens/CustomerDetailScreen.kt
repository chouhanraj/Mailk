package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.CustomerMonthlySummary
import com.example.data.MilkEntry
import com.example.data.MilkShift
import com.example.data.Payment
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
import com.example.ui.theme.MorningSkyContainer
import com.example.util.BillShareUtils
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    data: DairyDataSnapshot,
    summary: CustomerMonthlySummary,
    monthKey: String,
    onBack: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onEditCustomer: (Customer) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onAddEntryClick: () -> Unit,
    onEditEntryClick: (MilkEntry) -> Unit,
    onDeleteEntryClick: (String) -> Unit,
    onRecordPaymentClick: () -> Unit,
    onDeletePaymentClick: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val customer = summary.customer

    var tabIndex by remember { mutableStateOf(0) } // 0 = Entries, 1 = Payments
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val monthEntries = remember(data.entries, customer.id, monthKey) {
        data.entries
            .filter { it.customerId == customer.id && it.monthKey == monthKey }
            .sortedWith(compareByDescending<MilkEntry> { it.dateKey }.thenBy { it.shift })
    }
    val monthPayments = remember(data.payments, customer.id, monthKey) {
        data.payments
            .filter { it.customerId == customer.id && it.monthKey == monthKey }
            .sortedByDescending { it.dateKey }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(customer.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            listOfNotNull(customer.displayCode, customer.phone.takeIf { it.isNotBlank() }).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditCustomer(customer) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit customer")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete customer",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    MonthNavigatorBar(
                        monthKey = monthKey,
                        onPrevious = { onShiftMonth(-1) },
                        onNext = { onShiftMonth(1) },
                    )
                }

                // Monthly Ledger Summary Card
                item {
                    LedgerCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SummaryItem(strings.totalLiters, FormatUtils.formatLiters(summary.totalLiters))
                                SummaryItem("Prev. Bal", FormatUtils.formatRupees(summary.previousBalance))
                                SummaryItem(strings.monthlyBill, FormatUtils.formatRupees(summary.totalBilled), DairyEmerald)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SummaryItem(strings.collectedAmount, FormatUtils.formatRupees(summary.totalPaid), DairySaffron)
                                val isAdvance = summary.advanceCredit > 0.01
                                SummaryItem(
                                    if (isAdvance) "Advance Credit" else strings.pendingAmount,
                                    FormatUtils.formatRupees(if (isAdvance) summary.advanceCredit else summary.amountDue),
                                    if (isAdvance) DairyEmerald else if (summary.amountDue > 0.01) DueRed else DairyEmerald,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val msg = strings.buildWhatsAppMessage(
                                            dairyName = data.settings.dairyName,
                                            customerName = customer.name,
                                            monthLabel = FormatUtils.formatDisplayMonth(monthKey),
                                            totalLiters = summary.totalLiters,
                                            monthBill = summary.totalBilled,
                                            previousBalance = summary.previousBalance,
                                            monthPaid = summary.totalPaid,
                                            finalBalance = summary.finalBalance,
                                            upiId = data.settings.upiId,
                                        )
                                        BillShareUtils.shareOnWhatsApp(context, customer.phone, msg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("whatsapp_bill_button"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("WhatsApp")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val pdf = BillShareUtils.generateMonthlyPdf(
                                            context = context,
                                            settings = data.settings,
                                            summary = summary,
                                            entries = monthEntries,
                                            payments = monthPayments,
                                        )
                                        BillShareUtils.sharePdfInvoice(context, pdf, customer.name)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_invoice_button"),
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("PDF Bill")
                                }
                            }
                        }
                    }
                }

                // Actions row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onAddEntryClick,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Add Milk")
                        }
                        FilledTonalButton(
                            onClick = onRecordPaymentClick,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Add Payment")
                        }
                    }
                }

                // Tab Toggle
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = tabIndex == 0,
                            onClick = { tabIndex = 0 },
                            label = { Text("${strings.entriesHistory} (${monthEntries.size})") },
                        )
                        FilterChip(
                            selected = tabIndex == 1,
                            onClick = { tabIndex = 1 },
                            label = { Text("${strings.paymentHistory} (${monthPayments.size})") },
                        )
                    }
                }

                if (tabIndex == 0) {
                    if (monthEntries.isEmpty()) {
                        item {
                            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No milk entries for ${FormatUtils.formatDisplayMonth(monthKey)}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(monthEntries, key = { it.id }) { entry ->
                            EntryHistoryCard(
                                entry = entry,
                                onEdit = { onEditEntryClick(entry) },
                                onDelete = { onDeleteEntryClick(entry.id) },
                            )
                        }
                    }
                } else {
                    if (monthPayments.isEmpty()) {
                        item {
                            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No payments recorded in ${FormatUtils.formatDisplayMonth(monthKey)}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(monthPayments, key = { it.id }) { payment ->
                            PaymentHistoryCard(
                                payment = payment,
                                onDelete = { onDeletePaymentClick(payment.id) },
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${customer.name}?") },
            text = { Text("This will remove the customer and all their milk entries and payment history.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCustomer(customer.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun SummaryItem(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun EntryHistoryCard(
    entry: MilkEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isMorning = entry.parsedShift == MilkShift.MORNING
    LedgerCard(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isMorning) Icons.Default.WbSunny else Icons.Default.NightsStay,
                contentDescription = null,
                tint = if (isMorning) MorningSky else DairySaffron,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${FormatUtils.formatDisplayDate(entry.dateKey)} • ${entry.parsedShift.labelEn}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    if (entry.edited == true) {
                        StatusBadge(
                            text = "Edited",
                            textColor = DairySaffron,
                            backgroundColor = DairySaffronContainer,
                        )
                    }
                }
                Text(
                    text = "${FormatUtils.formatLiters(entry.liters)} × ${FormatUtils.formatRupees(entry.ratePerLiter)}/L",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = FormatUtils.formatRupees(entry.amount),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = DairyEmerald,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PaymentHistoryCard(
    payment: Payment,
    onDelete: () -> Unit,
) {
    LedgerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatusBadge(
                text = payment.parsedMethod.labelEn,
                textColor = if (payment.parsedMethod.name == "UPI") DairySaffron else DairyEmerald,
                backgroundColor = if (payment.parsedMethod.name == "UPI") DairySaffronContainer else DairyEmeraldContainer,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatDisplayDate(payment.dateKey),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                val meta = listOfNotNull(
                    payment.referenceId?.takeIf { it.isNotBlank() }?.let { "Ref: $it" },
                    payment.note?.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = FormatUtils.formatRupees(payment.amount),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = DairyEmerald,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete payment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
