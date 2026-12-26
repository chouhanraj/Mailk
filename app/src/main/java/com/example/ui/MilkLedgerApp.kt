package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.Customer
import com.example.data.LanguageMode
import com.example.data.MilkEntry
import com.example.data.MilkLedgerRepository
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SetDailyRateDialog
import com.example.ui.components.SingleEntryDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DailyEntryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.util.AppStrings
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.DairyDataSnapshot
import com.example.viewmodel.MilkLedgerViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    ENTRY(Icons.Filled.EditNote, Icons.Outlined.EditNote),
    CUSTOMERS(Icons.Filled.Groups, Icons.Outlined.Groups),
    REPORTS(Icons.Filled.Assessment, Icons.Outlined.Assessment),
}

@Composable
fun MilkLedgerApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preAuthLanguage by remember { mutableStateOf(LanguageMode.BOTH) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            languageMode = preAuthLanguage,
            onLanguageChange = { preAuthLanguage = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedMilkLedgerRoot(
                currentUserId = uid,
                userEmail = user.email,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMilkLedgerRoot(
    currentUserId: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MilkLedgerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MilkLedgerViewModel(
                    repository = MilkLedgerRepository(db),
                    currentUserId = currentUserId,
                    initialOwnerEmail = userEmail,
                )
            }
        },
    )

    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val selectedShift by viewModel.selectedShift.collectAsStateWithLifecycle()
    val langOverride by viewModel.localLanguageOverride.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeCustomerId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    // Modal Dialog states
    var showCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var paymentTargetCustomer by remember { mutableStateOf<Customer?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var rateDialogDateKey by remember { mutableStateOf(FormatUtils.todayDateKey()) }
    var entryDialogCustomer by remember { mutableStateOf<Customer?>(null) }
    var entryDialogEditing by remember { mutableStateOf<MilkEntry?>(null) }

    val dataSnapshot = (dataState as? UiState.Success)?.data
    val effectiveLang = langOverride ?: dataSnapshot?.settings?.parsedLanguageMode ?: LanguageMode.BOTH
    val strings = remember(effectiveLang) { AppStrings(effectiveLang) }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        when (val state = dataState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Could not load dairy ledger",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(16.dp))
                        Button(onClick = { signOutUser(credentialManager, scope) }) {
                            Text(strings.signOut)
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = state.data
                val overview = remember(data, selectedMonthKey) {
                    viewModel.buildMonthlyOverview(data, selectedMonthKey)
                }

                // Secondary route: Settings
                if (showSettings) {
                    SettingsScreen(
                        settings = data.settings,
                        dailyRates = data.dailyRates.values.sortedByDescending { it.dateKey }.take(10),
                        userEmail = userEmail,
                        onBack = { showSettings = false },
                        onSaveSettings = { name, owner, phone, upi, rate, rMode, eMode, lMode ->
                            viewModel.saveSettings(name, owner, phone, upi, rate, rMode, eMode, lMode)
                        },
                        onSignOut = { signOutUser(credentialManager, scope) },
                        onDeleteAccountConfirmed = {
                            scope.launch {
                                val wipe = viewModel.wipeAllUserData()
                                if (wipe.isFailure) {
                                    snackbarHostState.showSnackbar("Failed to delete cloud data. Please try again.")
                                    return@launch
                                }
                                try {
                                    Firebase.auth.currentUser?.delete()?.await()
                                    signOutUser(credentialManager, scope)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar(
                                        e.localizedMessage ?: "Data cleared. Please re-sign in to remove account."
                                    )
                                    signOutUser(credentialManager, scope)
                                }
                            }
                        },
                    )
                } else if (activeCustomerId != null) {
                    val summary = overview.customerSummaries.firstOrNull { it.customer.id == activeCustomerId }
                    if (summary == null) {
                        activeCustomerId = null
                    } else {
                        CustomerDetailScreen(
                            data = data,
                            summary = summary,
                            monthKey = selectedMonthKey,
                            onBack = { activeCustomerId = null },
                            onShiftMonth = { viewModel.shiftSelectedMonth(it) },
                            onEditCustomer = {
                                editingCustomer = it
                                showCustomerDialog = true
                            },
                            onDeleteCustomer = { id ->
                                viewModel.deleteCustomer(id) { activeCustomerId = null }
                            },
                            onAddEntryClick = {
                                entryDialogCustomer = summary.customer
                                entryDialogEditing = null
                            },
                            onEditEntryClick = { entry ->
                                entryDialogCustomer = summary.customer
                                entryDialogEditing = entry
                            },
                            onDeleteEntryClick = { viewModel.deleteEntry(it) },
                            onRecordPaymentClick = {
                                paymentTargetCustomer = summary.customer
                                showPaymentDialog = true
                            },
                            onDeletePaymentClick = { viewModel.deletePayment(it) },
                        )
                    }
                } else {
                    MainScaffoldShell(
                        data = data,
                        overview = overview,
                        currentTab = currentTab,
                        selectedDateKey = selectedDateKey,
                        selectedMonthKey = selectedMonthKey,
                        selectedShift = selectedShift,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        onSelectTab = { currentTab = it },
                        onOpenSettings = { showSettings = true },
                        onOpenCustomer = { activeCustomerId = it },
                        onAddCustomerClick = {
                            editingCustomer = null
                            showCustomerDialog = true
                        },
                        onRecordPaymentClick = { customer ->
                            if (data.customers.isEmpty()) {
                                editingCustomer = null
                                showCustomerDialog = true
                            } else {
                                paymentTargetCustomer = customer
                                showPaymentDialog = true
                            }
                        },
                        onEditRateClick = { dateKey ->
                            rateDialogDateKey = dateKey
                            showRateDialog = true
                        },
                    )
                }

                // Shared Dialogs
                if (showCustomerDialog) {
                    CustomerFormDialog(
                        initial = editingCustomer,
                        onDismiss = { showCustomerDialog = false; editingCustomer = null },
                        onSave = { name, phone, email, address, joiningDate, notes, mL, eL, cRate, active ->
                            val existing = editingCustomer
                            if (existing == null) {
                                viewModel.addCustomer(
                                    data, name, phone, email, address, joiningDate, notes, mL, eL, cRate
                                ) { showCustomerDialog = false }
                            } else {
                                viewModel.updateCustomer(
                                    existing.id, name, phone, email, address, joiningDate, notes, mL, eL, cRate, active
                                ) {
                                    showCustomerDialog = false
                                    editingCustomer = null
                                }
                            }
                        },
                    )
                }

                if (showPaymentDialog) {
                    val pre = paymentTargetCustomer
                    val defaultDue = pre?.let { c ->
                        overview.customerSummaries.firstOrNull { it.customer.id == c.id }?.amountDue
                    }
                    RecordPaymentDialog(
                        customers = data.customers,
                        preselectedCustomer = pre,
                        defaultAmount = defaultDue,
                        onDismiss = { showPaymentDialog = false; paymentTargetCustomer = null },
                        onSave = { customer, amount, method, dateKey, refId, note ->
                            viewModel.recordPayment(customer, amount, method, dateKey, refId, note) {
                                showPaymentDialog = false
                                paymentTargetCustomer = null
                            }
                        },
                    )
                }

                if (showRateDialog) {
                    val dailyObj = data.dailyRates[rateDialogDateKey]
                    val currentRate = viewModel.effectiveRateForDate(data, rateDialogDateKey)
                    SetDailyRateDialog(
                        dateKey = rateDialogDateKey,
                        currentRate = currentRate,
                        currentMorningRate = dailyObj?.morningRate,
                        currentEveningRate = dailyObj?.eveningRate,
                        currentNote = dailyObj?.note,
                        onDismiss = { showRateDialog = false },
                        onSave = { rate, mRate, eRate, note ->
                            viewModel.setDailyRate(rateDialogDateKey, rate, mRate, eRate, note) {
                                showRateDialog = false
                            }
                        },
                    )
                }

                entryDialogCustomer?.let { targetCustomer ->
                    val defaultRate = viewModel.effectiveRateForDate(data, selectedDateKey, targetCustomer, selectedShift)
                    SingleEntryDialog(
                        customer = targetCustomer,
                        initialDateKey = selectedDateKey,
                        initialEntry = entryDialogEditing,
                        defaultRate = defaultRate,
                        onDismiss = {
                            entryDialogCustomer = null
                            entryDialogEditing = null
                        },
                        onSave = { dateKey, shift, liters, rate, note ->
                            viewModel.saveMilkEntry(targetCustomer, dateKey, shift, liters, rate, note) {
                                entryDialogCustomer = null
                                entryDialogEditing = null
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffoldShell(
    data: DairyDataSnapshot,
    overview: com.example.data.MonthlyOverview,
    currentTab: MainTab,
    selectedDateKey: String,
    selectedMonthKey: String,
    selectedShift: com.example.data.MilkShift,
    snackbarHostState: SnackbarHostState,
    viewModel: MilkLedgerViewModel,
    onSelectTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomer: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    onRecordPaymentClick: (Customer?) -> Unit,
    onEditRateClick: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val tabLabels = mapOf(
        MainTab.HOME to strings.navHome,
        MainTab.ENTRY to strings.navEntry,
        MainTab.CUSTOMERS to strings.navCustomers,
        MainTab.REPORTS to strings.navReports,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val todayKey = FormatUtils.todayDateKey()

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                MainTab.HOME -> strings.appTitle
                                MainTab.ENTRY -> strings.dailyEntry
                                MainTab.CUSTOMERS -> strings.navCustomers
                                MainTab.REPORTS -> strings.monthlyReport
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button"),
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
            floatingActionButton = {
                if (currentTab == MainTab.CUSTOMERS) {
                    FloatingActionButton(
                        onClick = onAddCustomerClick,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_customer"),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Customer")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab],
                                    )
                                },
                                label = { Text(tabLabels[tab] ?: "") },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab],
                                    )
                                },
                                label = { Text(tabLabels[tab] ?: "") },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        MainTab.HOME -> DashboardScreen(
                            data = data,
                            overview = overview,
                            todayDateKey = todayKey,
                            todayRate = viewModel.effectiveRateForDate(data, todayKey),
                            onGoToEntry = { onSelectTab(MainTab.ENTRY) },
                            onGoToCustomers = { onSelectTab(MainTab.CUSTOMERS) },
                            onOpenCustomer = onOpenCustomer,
                            onAddCustomerClick = onAddCustomerClick,
                            onRecordPaymentClick = onRecordPaymentClick,
                            onEditRateClick = { onEditRateClick(todayKey) },
                        )

                        MainTab.ENTRY -> DailyEntryScreen(
                            data = data,
                            selectedDateKey = selectedDateKey,
                            selectedShift = selectedShift,
                            effectiveDateRate = viewModel.effectiveRateForDate(data, selectedDateKey, shift = selectedShift),
                            resolveRate = { c -> viewModel.effectiveRateForDate(data, selectedDateKey, c, selectedShift) },
                            onShiftDate = { viewModel.shiftSelectedDate(it) },
                            onJumpToday = { viewModel.setSelectedDate(todayKey) },
                            onSelectShift = { viewModel.setSelectedShift(it) },
                            onEditDailyRate = { onEditRateClick(selectedDateKey) },
                            onFillDefaults = { viewModel.fillDefaultEntries(data, selectedDateKey, selectedShift) },
                            onAdjustEntry = { customer, newLiters, rate ->
                                viewModel.saveMilkEntry(customer, selectedDateKey, selectedShift, newLiters, rate, silent = true)
                            },
                            onOpenCustomer = onOpenCustomer,
                            onAddCustomerClick = onAddCustomerClick,
                        )

                        MainTab.CUSTOMERS -> CustomersScreen(
                            data = data,
                            overview = overview,
                            onOpenCustomer = onOpenCustomer,
                            onAddCustomerClick = onAddCustomerClick,
                            onPayClick = { onRecordPaymentClick(it) },
                        )

                        MainTab.REPORTS -> ReportsScreen(
                            data = data,
                            overview = overview,
                            monthKey = selectedMonthKey,
                            onShiftMonth = { viewModel.shiftSelectedMonth(it) },
                            onOpenCustomer = onOpenCustomer,
                        )
                    }
                }
            }
        }
    }
}
