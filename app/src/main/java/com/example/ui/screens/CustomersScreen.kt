package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Customer
import com.example.data.MonthlyOverview
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.LedgerCard
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DairyEmerald
import com.example.ui.theme.DairyEmeraldContainer
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.util.BillShareUtils
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot

@Composable
fun CustomersScreen(
    data: DairyDataSnapshot,
    overview: MonthlyOverview,
    onOpenCustomer: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    onPayClick: (Customer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showOnlyPending by remember { mutableStateOf(false) }

    val filtered = remember(overview.customerSummaries, query, showOnlyPending) {
        overview.customerSummaries.filter { summary ->
            val matchesQuery = query.isBlank() ||
                summary.customer.name.contains(query, ignoreCase = true) ||
                summary.customer.phone.contains(query, ignoreCase = true) ||
                summary.customer.displayCode.contains(query, ignoreCase = true) ||
                summary.customer.address.contains(query, ignoreCase = true)
            val matchesFilter = !showOnlyPending || summary.allTimePending > 0.5
            matchesQuery && matchesFilter
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchCustomers) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_customers_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showOnlyPending,
                        onClick = { showOnlyPending = false },
                        label = { Text("All (${overview.customerSummaries.size})") },
                    )
                    FilterChip(
                        selected = showOnlyPending,
                        onClick = { showOnlyPending = true },
                        label = {
                            val pendingCount = overview.customerSummaries.count { it.allTimePending > 0.5 }
                            Text("Pending ($pendingCount)")
                        },
                    )
                }
            }

            if (data.customers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LocalArtworkImage(
                            resId = R.drawable.img_empty_customers,
                            contentDescription = "No customers illustration",
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(strings.noCustomersTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            strings.noCustomersHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onAddCustomerClick) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.addCustomer)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.customer.id }) { summary ->
                        val c = summary.customer
                        LedgerCard(
                            onClick = { onOpenCustomer(c.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_card_${c.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CustomerAvatar(name = c.name)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = c.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = c.displayCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (!c.active) {
                                            StatusBadge(
                                                text = "Paused",
                                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append("M: ${FormatUtils.formatLiters(c.defaultMorningLiters)}")
                                            append(" • E: ${FormatUtils.formatLiters(c.defaultEveningLiters)}")
                                            c.customRatePerLiter?.let {
                                                append(" • ${FormatUtils.formatRupees(it)}/L")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val due = summary.finalBalance
                                    val badgeText = when {
                                        due > 0.5 -> "Due ${FormatUtils.formatRupees(due)}"
                                        due < -0.5 -> "Advance ${FormatUtils.formatRupees(-due)}"
                                        else -> "Settled ✓"
                                    }
                                    StatusBadge(
                                        text = badgeText,
                                        textColor = if (due > 0.5) DueRed else DairyEmerald,
                                        backgroundColor = if (due > 0.5) DueRedContainer else DairyEmeraldContainer,
                                    )
                                }
                                IconButton(onClick = { onPayClick(c) }) {
                                    Icon(
                                        Icons.Default.Payments,
                                        contentDescription = "Record payment",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val msg = strings.buildWhatsAppMessage(
                                            dairyName = data.settings.dairyName,
                                            customerName = c.name,
                                            monthLabel = FormatUtils.formatDisplayMonth(overview.monthKey),
                                            totalLiters = summary.totalLiters,
                                            monthBill = summary.totalBilled,
                                            previousBalance = summary.previousBalance,
                                            monthPaid = summary.totalPaid,
                                            finalBalance = summary.finalBalance,
                                            upiId = data.settings.upiId,
                                        )
                                        BillShareUtils.shareOnWhatsApp(context, c.phone, msg)
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Share,
                                        contentDescription = "Share WhatsApp bill",
                                        tint = DairyEmerald,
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
