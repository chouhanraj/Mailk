package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.EntryMode
import com.example.data.MilkEntry
import com.example.data.MilkShift
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.LedgerCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DairyEmerald
import com.example.ui.theme.DairyEmeraldContainer
import com.example.ui.theme.DairySaffron
import com.example.ui.theme.DairySaffronContainer
import com.example.ui.theme.MorningSky
import com.example.ui.theme.MorningSkyContainer
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot

@Composable
fun DailyEntryScreen(
    data: DairyDataSnapshot,
    selectedDateKey: String,
    selectedShift: MilkShift,
    effectiveDateRate: Double,
    resolveRate: (Customer) -> Double,
    onShiftDate: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onSelectShift: (MilkShift) -> Unit,
    onEditDailyRate: () -> Unit,
    onFillDefaults: () -> Unit,
    onAdjustEntry: (customer: Customer, newLiters: Double, rate: Double) -> Unit,
    onOpenCustomer: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val activeCustomers = data.customers.filter { it.active }
    val entryMap = data.entries
        .filter { it.dateKey == selectedDateKey && it.parsedShift == selectedShift }
        .associateBy { it.customerId }

    val shiftTotalLiters = entryMap.values.sumOf { it.liters }
    val shiftTotalAmount = entryMap.values.sumOf { it.amount }
    val savedCount = entryMap.values.count { it.liters > 0.0 }
    val entryMode = data.settings.parsedEntryMode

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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DateNavigatorBar(
                    dateKey = selectedDateKey,
                    onPrevious = { onShiftDate(-1) },
                    onNext = { onShiftDate(1) },
                    onToday = onJumpToday,
                )

                // Shift selector + Rate pill row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (entryMode != EntryMode.EVENING) {
                            FilterChip(
                                selected = selectedShift == MilkShift.MORNING,
                                onClick = { onSelectShift(MilkShift.MORNING) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = if (selectedShift == MilkShift.MORNING) MorningSky else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(strings.morningShort) },
                                modifier = Modifier.testTag("shift_morning_chip"),
                            )
                        }
                        if (entryMode != EntryMode.MORNING) {
                            FilterChip(
                                selected = selectedShift == MilkShift.EVENING,
                                onClick = { onSelectShift(MilkShift.EVENING) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.NightsStay,
                                        contentDescription = null,
                                        tint = if (selectedShift == MilkShift.EVENING) DairySaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(strings.eveningShort) },
                                modifier = Modifier.testTag("shift_evening_chip"),
                            )
                        }
                    }

                    Surface(
                        onClick = onEditDailyRate,
                        shape = RoundedCornerShape(14.dp),
                        color = DairyEmeraldContainer,
                        border = BorderStroke(1.dp, DairyEmerald.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("entry_rate_chip"),
                    ) {
                        Text(
                            text = "${FormatUtils.formatRupees(effectiveDateRate)}/L ✎",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = DairyEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                // Shift summary + Fill Defaults
                LedgerCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "${FormatUtils.formatLiters(shiftTotalLiters)}  •  ${FormatUtils.formatRupees(shiftTotalAmount)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$savedCount / ${activeCustomers.size} customers saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(
                            onClick = onFillDefaults,
                            modifier = Modifier.testTag("fill_defaults_button"),
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(strings.fillDefaults)
                        }
                    }
                }
            }

            if (activeCustomers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.noCustomersTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            strings.noCustomersHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onAddCustomerClick) { Text(strings.addCustomer) }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(activeCustomers, key = { it.id }) { customer ->
                        val existingEntry = entryMap[customer.id]
                        val lockedRate = existingEntry?.ratePerLiter ?: resolveRate(customer)
                        CustomerEntryRow(
                            customer = customer,
                            shift = selectedShift,
                            entry = existingEntry,
                            effectiveRate = lockedRate,
                            hasDailyOverride = existingEntry != null,
                            onDecrement = {
                                val current = existingEntry?.liters ?: 0.0
                                val next = (current - 0.5).coerceAtLeast(0.0)
                                onAdjustEntry(customer, next, lockedRate)
                            },
                            onIncrement = {
                                val current = existingEntry?.liters ?: 0.0
                                val step = if (current == 0.0) {
                                    val def = if (selectedShift == MilkShift.MORNING) {
                                        customer.defaultMorningLiters
                                    } else {
                                        customer.defaultEveningLiters
                                    }
                                    if (def > 0.0) def else 0.5
                                } else {
                                    current + 0.5
                                }
                                onAdjustEntry(customer, step, lockedRate)
                            },
                            onOpen = { onOpenCustomer(customer.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerEntryRow(
    customer: Customer,
    shift: MilkShift,
    entry: MilkEntry?,
    effectiveRate: Double,
    hasDailyOverride: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onOpen: () -> Unit,
) {
    val liters = entry?.liters ?: 0.0
    val amount = entry?.amount ?: 0.0
    val defaultQty = if (shift == MilkShift.MORNING) {
        customer.defaultMorningLiters
    } else {
        customer.defaultEveningLiters
    }

    LedgerCard(
        onClick = onOpen,
        borderColor = if (liters > 0.0) DairyEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entry_row_${customer.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CustomerAvatar(
                name = customer.name,
                containerColor = if (liters > 0.0) DairyEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (liters > 0.0) DairyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${FormatUtils.formatRupees(effectiveRate)}/L",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (liters > 0.0) {
                        StatusBadge(
                            text = FormatUtils.formatRupees(amount),
                            textColor = DairyEmerald,
                            backgroundColor = DairyEmeraldContainer,
                        )
                    } else if (defaultQty > 0.0) {
                        Text(
                            text = "• Default ${FormatUtils.formatLiters(defaultQty)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (hasDailyOverride && customer.customRatePerLiter != null) {
                        StatusBadge(
                            text = "Locked",
                            textColor = DairySaffron,
                            backgroundColor = DairySaffronContainer,
                        )
                    }
                }
            }

            // Accessible 48dp stepper controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier.testTag("entry_dec_${customer.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Decrease milk",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = FormatUtils.formatNumberClean(liters),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (liters > 0.0) DairyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier.testTag("entry_inc_${customer.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Increase milk",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
