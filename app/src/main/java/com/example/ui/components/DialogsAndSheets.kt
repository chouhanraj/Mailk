package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.MilkEntry
import com.example.data.MilkShift
import com.example.data.PaymentMethod
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings

@Composable
fun CustomerFormDialog(
    initial: Customer? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        email: String?,
        address: String,
        joiningDate: String,
        notes: String?,
        morningLiters: Double,
        eveningLiters: Double,
        customRate: Double?,
        active: Boolean,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "") }
    var joiningDate by remember(initial) {
        mutableStateOf(initial?.joiningDate ?: FormatUtils.todayDateKey())
    }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var morning by remember(initial) {
        mutableStateOf(FormatUtils.formatNumberClean(initial?.defaultMorningLiters ?: 1.0))
    }
    var evening by remember(initial) {
        mutableStateOf(FormatUtils.formatNumberClean(initial?.defaultEveningLiters ?: 0.0))
    }
    var customRate by remember(initial) {
        mutableStateOf(initial?.customRatePerLiter?.let { FormatUtils.formatNumberClean(it) } ?: "")
    }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) strings.addCustomer else "${strings.edit} • ${initial.displayCode}",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); errorText = null },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                    label = { Text(strings.mobileNumber) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(100) },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(200) },
                    label = { Text(strings.address) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = morning,
                        onValueChange = { morning = it },
                        label = { Text(strings.morningShort + " (L)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = evening,
                        onValueChange = { evening = it },
                        label = { Text(strings.eveningShort + " (L)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = customRate,
                        onValueChange = { customRate = it },
                        label = { Text("Rate ₹/L") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = joiningDate,
                        onValueChange = { joiningDate = it.take(10) },
                        label = { Text("Join Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240) },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Active Customer", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val mVal = morning.toDoubleOrNull() ?: 0.0
                    val eVal = evening.toDoubleOrNull() ?: 0.0
                    val rateVal = customRate.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    when {
                        cleanName.isEmpty() -> errorText = "Please enter customer name"
                        mVal < 0 || mVal > 200 || eVal < 0 || eVal > 200 ->
                            errorText = "Liters must be between 0 and 200"
                        customRate.isNotBlank() && (rateVal == null || rateVal <= 0 || rateVal > 1000) ->
                            errorText = "Custom rate must be between 1 and 1000"
                        !FormatUtils.isValidDateKey(joiningDate) ->
                            errorText = "Use YYYY-MM-DD for joining date"
                        else -> onSave(
                            cleanName,
                            phone,
                            email.trim().ifEmpty { null },
                            address,
                            joiningDate,
                            notes.trim().ifEmpty { null },
                            mVal,
                            eVal,
                            rateVal,
                            active,
                        )
                    }
                },
                modifier = Modifier.testTag("save_customer_button"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
fun RecordPaymentDialog(
    customers: List<Customer>,
    preselectedCustomer: Customer? = null,
    defaultAmount: Double? = null,
    onDismiss: () -> Unit,
    onSave: (
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        dateKey: String,
        referenceId: String?,
        note: String?,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    var selectedCustomer by remember {
        mutableStateOf(preselectedCustomer ?: customers.firstOrNull())
    }
    var amountText by remember {
        mutableStateOf(
            defaultAmount?.takeIf { it > 0 }?.let { FormatUtils.formatNumberClean(it) } ?: ""
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateKey by remember { mutableStateOf(FormatUtils.todayDateKey()) }
    var referenceId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.recordPayment, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (preselectedCustomer == null && customers.isNotEmpty()) {
                    Text(
                        text = strings.customerName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        customers.take(6).forEach { customer ->
                            FilterChip(
                                selected = selectedCustomer?.id == customer.id,
                                onClick = { selectedCustomer = customer },
                                label = { Text("${customer.name} (${customer.displayCode})") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Text(
                        text = selectedCustomer?.let { "${it.name} (${it.displayCode})" } ?: "No customer available",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input"),
                )

                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PaymentMethod.entries.take(2).forEach { pm ->
                            FilterChip(
                                selected = method == pm,
                                onClick = { method = pm },
                                label = { Text(pm.labelEn) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PaymentMethod.entries.drop(2).forEach { pm ->
                            FilterChip(
                                selected = method == pm,
                                onClick = { method = pm },
                                label = { Text(pm.labelEn) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = referenceId,
                    onValueChange = { referenceId = it.take(80) },
                    label = { Text("Transaction Ref / UTR (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(160) },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val customer = selectedCustomer
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        customer == null -> errorText = "Please select a customer"
                        amount <= 0 || amount > 1_000_000 -> errorText = "Enter a valid amount"
                        !FormatUtils.isValidDateKey(dateKey) -> errorText = "Use YYYY-MM-DD date format"
                        else -> onSave(
                            customer,
                            amount,
                            method,
                            dateKey,
                            referenceId.trim().ifEmpty { null },
                            note.trim().ifEmpty { null },
                        )
                    }
                },
                modifier = Modifier.testTag("save_payment_button"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
fun SetDailyRateDialog(
    dateKey: String,
    currentRate: Double,
    currentMorningRate: Double?,
    currentEveningRate: Double?,
    currentNote: String?,
    onDismiss: () -> Unit,
    onSave: (rate: Double, morningRate: Double?, eveningRate: Double?, note: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var rateText by remember { mutableStateOf(FormatUtils.formatNumberClean(currentRate)) }
    var morningRateText by remember {
        mutableStateOf(currentMorningRate?.let { FormatUtils.formatNumberClean(it) } ?: "")
    }
    var eveningRateText by remember {
        mutableStateOf(currentEveningRate?.let { FormatUtils.formatNumberClean(it) } ?: "")
    }
    var noteText by remember { mutableStateOf(currentNote ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Rate • ${FormatUtils.formatDisplayDate(dateKey)}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.rateNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; errorText = null },
                    label = { Text("Standard Rate (₹/L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_rate_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = morningRateText,
                        onValueChange = { morningRateText = it; errorText = null },
                        label = { Text("Morning ₹/L") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = eveningRateText,
                        onValueChange = { eveningRateText = it; errorText = null },
                        label = { Text("Evening ₹/L") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(120) },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = rateText.toDoubleOrNull()
                    val mRate = morningRateText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val eRate = eveningRateText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    when {
                        value == null || value <= 0 || value > 1000 ->
                            errorText = "Enter standard rate between ₹1 and ₹1,000"
                        morningRateText.isNotBlank() && (mRate == null || mRate <= 0 || mRate > 1000) ->
                            errorText = "Morning rate must be ₹1–₹1,000"
                        eveningRateText.isNotBlank() && (eRate == null || eRate <= 0 || eRate > 1000) ->
                            errorText = "Evening rate must be ₹1–₹1,000"
                        else -> onSave(value, mRate, eRate, noteText.ifBlank { null })
                    }
                },
                modifier = Modifier.testTag("save_daily_rate_button"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
fun SingleEntryDialog(
    customer: Customer,
    initialDateKey: String,
    initialEntry: MilkEntry? = null,
    defaultRate: Double,
    onDismiss: () -> Unit,
    onSave: (dateKey: String, shift: MilkShift, liters: Double, rate: Double, note: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var dateKey by remember { mutableStateOf(initialEntry?.dateKey ?: initialDateKey) }
    var shift by remember { mutableStateOf(initialEntry?.parsedShift ?: MilkShift.MORNING) }
    var litersText by remember {
        mutableStateOf(
            FormatUtils.formatNumberClean(
                initialEntry?.liters ?: customer.defaultMorningLiters.coerceAtLeast(0.5)
            )
        )
    }
    var rateText by remember {
        mutableStateOf(FormatUtils.formatNumberClean(initialEntry?.ratePerLiter ?: defaultRate))
    }
    var note by remember { mutableStateOf(initialEntry?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewAmount = (litersText.toDoubleOrNull() ?: 0.0) * (rateText.toDoubleOrNull() ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "Add Milk Entry" else "Edit Milk Entry") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    enabled = initialEntry == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MilkShift.entries.forEach { s ->
                        FilterChip(
                            selected = shift == s,
                            onClick = { if (initialEntry == null) shift = s },
                            label = { Text("${s.labelEn} / ${s.labelHi}") },
                            enabled = initialEntry == null || shift == s,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { litersText = it; errorText = null },
                        label = { Text("Liters") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it; errorText = null },
                        label = { Text("Rate ₹/L") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Total: ${FormatUtils.formatRupees(previewAmount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val l = litersText.toDoubleOrNull()
                    val r = rateText.toDoubleOrNull()
                    when {
                        !FormatUtils.isValidDateKey(dateKey) -> errorText = "Use YYYY-MM-DD date format"
                        l == null || l < 0 || l > 500 -> errorText = "Enter liters 0–500"
                        r == null || r <= 0 || r > 1000 -> errorText = "Enter rate ₹1–₹1000"
                        else -> onSave(dateKey, shift, l, r, note.ifBlank { null })
                    }
                },
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy Policy • गोपनीयता नीति") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Milk Ledger is 100% ad-free and does not integrate any third-party advertising SDKs.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Data Collected: Your Google account identifier (email/UID) for authentication, plus the dairy settings, customer records, daily milk entries, and payments you explicitly enter.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Security: All records are encrypted in transit and stored privately under your authenticated user ID with strict Firestore access rules. No other user can view your data.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Permissions: Only standard internet access is used for cloud sync. No contacts, camera, location, or broad storage permissions are requested.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Account Deletion: You can permanently delete your account and all cloud records anytime from Settings → Delete Account & Data.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun DeleteAccountConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(strings.deleteAccount, color = MaterialTheme.colorScheme.error)
        },
        text = {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(strings.deleteAccountWarning, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Note: Google may require recent sign-in to complete account deletion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_delete_account_button"),
            ) { Text(strings.delete) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
