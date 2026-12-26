package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.data.DairySettings
import com.example.data.DailyRate
import com.example.data.EntryMode
import com.example.data.LanguageMode
import com.example.data.RateMode
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.LedgerCard
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DairyEmerald
import com.example.ui.theme.DairyEmeraldContainer
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: DairySettings,
    dailyRates: List<DailyRate> = emptyList(),
    userEmail: String?,
    onBack: () -> Unit,
    onSaveSettings: (
        dairyName: String,
        ownerName: String,
        phone: String,
        upiId: String,
        defaultRate: Double,
        rateMode: RateMode,
        entryMode: EntryMode,
        languageMode: LanguageMode,
    ) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountConfirmed: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    var dairyName by remember(settings) { mutableStateOf(settings.dairyName) }
    var ownerName by remember(settings) { mutableStateOf(settings.ownerName) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var upiId by remember(settings) { mutableStateOf(settings.upiId) }
    var defaultRate by remember(settings) { mutableStateOf(FormatUtils.formatNumberClean(settings.defaultRate)) }
    var rateMode by remember(settings) { mutableStateOf(settings.parsedRateMode) }
    var entryMode by remember(settings) { mutableStateOf(settings.parsedEntryMode) }
    var languageMode by remember(settings) { mutableStateOf(settings.parsedLanguageMode) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var showPrivacy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settings) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Cloud Account Card
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = DairyEmerald)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                userEmail ?: "Google Account",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                "Online Cloud Backup Active • 100% Ad-Free",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusBadge("SYNCED", DairyEmerald, DairyEmeraldContainer)
                    }
                }

                // Dairy Configuration
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(strings.dairyProfile, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = dairyName,
                            onValueChange = { dairyName = it.take(80) },
                            label = { Text(strings.dairyName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it.take(80) },
                            label = { Text(strings.ownerName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text(strings.mobileNumber) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it.take(80) },
                            label = { Text(strings.upiId) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = defaultRate,
                            onValueChange = { defaultRate = it; errorText = null },
                            label = { Text(strings.defaultFixedRate) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text(strings.rateSettingMode, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RateMode.entries.forEach { rm ->
                                FilterChip(
                                    selected = rateMode == rm,
                                    onClick = { rateMode = rm },
                                    label = { Text(rm.labelEn, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }

                        Text(strings.entryShiftMode, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EntryMode.entries.forEach { em ->
                                FilterChip(
                                    selected = entryMode == em,
                                    onClick = { entryMode = em },
                                    label = {
                                        Text(
                                            when (em) {
                                                EntryMode.BOTH -> "M + E"
                                                EntryMode.MORNING -> "Morning"
                                                EntryMode.EVENING -> "Evening"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                        }

                        Text(strings.language, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LanguageMode.entries.forEach { lm ->
                                FilterChip(
                                    selected = languageMode == lm,
                                    onClick = { languageMode = lm },
                                    label = { Text(lm.displayLabel, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }

                        errorText?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val r = defaultRate.toDoubleOrNull()
                                when {
                                    dairyName.trim().isEmpty() -> errorText = "Dairy name is required"
                                    r == null || r <= 0 || r > 1000 -> errorText = "Rate must be ₹1–₹1000"
                                    else -> onSaveSettings(
                                        dairyName, ownerName, phone, upiId, r, rateMode, entryMode, languageMode
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button"),
                        ) { Text(strings.save) }
                    }
                }

                // Rate History Card
                if (dailyRates.isNotEmpty()) {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    "Recent Rate History",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            dailyRates.forEachIndexed { index, rate ->
                                if (index > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            FormatUtils.formatDisplayDate(rate.dateKey),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        )
                                        val details = buildList {
                                            rate.morningRate?.takeIf { it > 0 }?.let {
                                                add("AM ₹${FormatUtils.formatNumberClean(it)}")
                                            }
                                            rate.eveningRate?.takeIf { it > 0 }?.let {
                                                add("PM ₹${FormatUtils.formatNumberClean(it)}")
                                            }
                                            rate.note?.takeIf { it.isNotBlank() }?.let { add(it) }
                                        }
                                        if (details.isNotEmpty()) {
                                            Text(
                                                details.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        "₹${FormatUtils.formatNumberClean(rate.ratePerLiter)}/L",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DairyEmerald,
                                    )
                                }
                            }
                        }
                    }
                }

                // Play Store Policy & Account Controls
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Privacy & Account", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { showPrivacy = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_policy_button"),
                        ) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.privacyPolicy)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.signOut)
                        }
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_button"),
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.deleteAccount)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }
    if (showDeleteConfirm) {
        DeleteAccountConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                onDeleteAccountConfirmed()
            },
        )
    }
}
