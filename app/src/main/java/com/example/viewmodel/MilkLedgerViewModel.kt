package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillingCalculator
import com.example.data.Customer
import com.example.data.DairySettings
import com.example.data.DailyRate
import com.example.data.EntryMode
import com.example.data.LanguageMode
import com.example.data.MilkEntry
import com.example.data.MilkLedgerRepository
import com.example.data.MilkShift
import com.example.data.MonthlyOverview
import com.example.data.Payment
import com.example.data.PaymentMethod
import com.example.data.RateMode
import com.example.util.FormatUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DairyDataSnapshot(
    val settings: DairySettings,
    val customers: List<Customer>,
    val dailyRates: Map<String, DailyRate>,
    val entries: List<MilkEntry>,
    val payments: List<Payment>,
)

class MilkLedgerViewModel(
    private val repository: MilkLedgerRepository,
    private val currentUserId: String,
    private val initialOwnerEmail: String?,
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(FormatUtils.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(FormatUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _selectedShift = MutableStateFlow(MilkShift.MORNING)
    val selectedShift: StateFlow<MilkShift> = _selectedShift.asStateFlow()

    private val _localLanguageOverride = MutableStateFlow<LanguageMode?>(null)
    val localLanguageOverride: StateFlow<LanguageMode?> = _localLanguageOverride.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val settingsFlow: Flow<DairySettings> = repository.observeSettings(currentUserId)
        .map { it ?: defaultSettings() }
    private val customersFlow: Flow<List<Customer>> = repository.observeCustomers(currentUserId)
    private val ratesFlow: Flow<List<DailyRate>> = repository.observeDailyRates(currentUserId)
    private val entriesFlow: Flow<List<MilkEntry>> = repository.observeEntries(currentUserId)
    private val paymentsFlow: Flow<List<Payment>> = repository.observePayments(currentUserId)

    val dataState: StateFlow<UiState<DairyDataSnapshot>> = combine(
        settingsFlow,
        customersFlow,
        ratesFlow,
        entriesFlow,
        paymentsFlow,
    ) { settings, customers, rates, entries, payments ->
        DairyDataSnapshot(
            settings = settings,
            customers = customers,
            dailyRates = rates.associateBy { it.dateKey },
            entries = entries,
            payments = payments,
        )
    }
        .map<DairyDataSnapshot, UiState<DairyDataSnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing dairy data", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync dairy ledger."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun defaultSettings(): DairySettings = DairySettings(
        userId = currentUserId,
        dairyName = "Milk Ledger Dairy",
        ownerName = initialOwnerEmail?.substringBefore("@") ?: "",
        defaultRate = 60.0,
        rateMode = RateMode.BOTH.name,
        entryMode = EntryMode.BOTH.name,
        languageMode = LanguageMode.BOTH.name,
    )

    fun setSelectedDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedDate(deltaDays: Int) {
        _selectedDateKey.value = FormatUtils.shiftDateKey(_selectedDateKey.value, deltaDays)
    }

    fun setSelectedMonth(monthKey: String) {
        _selectedMonthKey.value = monthKey
    }

    fun shiftSelectedMonth(deltaMonths: Int) {
        _selectedMonthKey.value = FormatUtils.shiftMonthKey(_selectedMonthKey.value, deltaMonths)
    }

    fun setSelectedShift(shift: MilkShift) {
        _selectedShift.value = shift
    }

    fun cycleLanguagePreview(mode: LanguageMode) {
        _localLanguageOverride.value = mode
        val current = (dataState.value as? UiState.Success)?.data?.settings ?: defaultSettings()
        saveSettings(
            dairyName = current.dairyName,
            ownerName = current.ownerName,
            phone = current.phone,
            upiId = current.upiId,
            defaultRate = current.defaultRate,
            rateMode = current.parsedRateMode,
            entryMode = current.parsedEntryMode,
            languageMode = mode,
            silent = true,
        )
    }

    fun effectiveRateForDate(
        data: DairyDataSnapshot,
        dateKey: String,
        customer: Customer? = null,
        shift: MilkShift? = null,
    ): Double {
        if (customer?.customRatePerLiter != null && customer.customRatePerLiter > 0) {
            return customer.customRatePerLiter
        }
        val mode = data.settings.parsedRateMode
        if (mode != RateMode.FIXED) {
            data.dailyRates[dateKey]?.let { daily ->
                return if (shift != null) daily.rateForShift(shift) else daily.ratePerLiter
            }
        }
        return data.settings.defaultRate
    }

    fun nextCustomerCode(data: DairyDataSnapshot): String {
        val maxNum = data.customers.mapNotNull { c ->
            c.customerCode?.removePrefix("ML-")?.toIntOrNull()
        }.maxOrNull() ?: 1000
        return "ML-${maxNum + 1}"
    }

    fun buildMonthlyOverview(
        data: DairyDataSnapshot,
        monthKey: String,
    ): MonthlyOverview {
        val customerSummaries = data.customers.map { customer ->
            BillingCalculator.calculateCustomerMonthlySummary(
                customer = customer,
                monthKey = monthKey,
                allEntries = data.entries,
                allPayments = data.payments,
            )
        }

        val monthEntries = data.entries.filter { it.monthKey == monthKey }
        val monthPayments = data.payments.filter { it.monthKey == monthKey }

        val morningLiters = monthEntries.filter { it.parsedShift == MilkShift.MORNING }.sumOf { it.liters }
        val eveningLiters = monthEntries.filter { it.parsedShift == MilkShift.EVENING }.sumOf { it.liters }
        val totalBilled = monthEntries.sumOf { it.amount }
        val totalPaid = monthPayments.sumOf { it.amount }
        val totalPending = customerSummaries.sumOf { it.amountDue }
        val totalAdvance = customerSummaries.sumOf { it.advanceCredit }

        val cash = monthPayments.filter { it.parsedMethod == PaymentMethod.CASH }.sumOf { it.amount }
        val upi = monthPayments.filter { it.parsedMethod == PaymentMethod.UPI }.sumOf { it.amount }
        val bank = monthPayments.filter { it.parsedMethod == PaymentMethod.BANK_TRANSFER }.sumOf { it.amount }
        val other = monthPayments.filter { it.parsedMethod == PaymentMethod.OTHER }.sumOf { it.amount }

        return MonthlyOverview(
            monthKey = monthKey,
            morningLiters = morningLiters,
            eveningLiters = eveningLiters,
            totalLiters = morningLiters + eveningLiters,
            totalBilled = totalBilled,
            totalPaid = totalPaid,
            totalPending = totalPending,
            totalAdvance = totalAdvance,
            cashCollected = cash,
            upiCollected = upi,
            bankCollected = bank,
            otherCollected = other,
            customerSummaries = customerSummaries,
        )
    }

    fun saveSettings(
        dairyName: String,
        ownerName: String,
        phone: String,
        upiId: String,
        defaultRate: Double,
        rateMode: RateMode,
        entryMode: EntryMode,
        languageMode: LanguageMode,
        silent: Boolean = false,
    ) {
        viewModelScope.launch {
            val result = repository.saveSettings(
                dairyName, ownerName, phone, upiId, defaultRate, rateMode, entryMode, languageMode
            )
            result.onSuccess {
                _localLanguageOverride.value = languageMode
                if (!silent) _messages.emit("Settings saved ✓")
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not save settings")
            }
        }
    }

    fun addCustomer(
        data: DairyDataSnapshot,
        name: String,
        phone: String,
        email: String?,
        address: String,
        joiningDate: String,
        notes: String?,
        defaultMorningLiters: Double,
        defaultEveningLiters: Double,
        customRatePerLiter: Double?,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val cleanPhone = phone.filter { it.isDigit() }
            if (cleanPhone.length >= 10 && data.customers.any { it.phone.filter { d -> d.isDigit() } == cleanPhone }) {
                _messages.emit("A customer with this phone number already exists.")
                return@launch
            }
            val result = repository.addCustomer(
                name = name,
                phone = phone,
                email = email,
                address = address,
                joiningDate = joiningDate,
                notes = notes,
                defaultMorningLiters = defaultMorningLiters,
                defaultEveningLiters = defaultEveningLiters,
                customRatePerLiter = customRatePerLiter,
                customerCode = nextCustomerCode(data),
            )
            result.onSuccess {
                _messages.emit("Customer added ✓")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not add customer")
            }
        }
    }

    fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        email: String?,
        address: String,
        joiningDate: String?,
        notes: String?,
        defaultMorningLiters: Double,
        defaultEveningLiters: Double,
        customRatePerLiter: Double?,
        active: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.updateCustomer(
                customerId, name, phone, email, address, joiningDate, notes,
                defaultMorningLiters, defaultEveningLiters, customRatePerLiter, active
            )
            result.onSuccess {
                _messages.emit("Customer updated ✓")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not update customer")
            }
        }
    }

    fun deleteCustomer(customerId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteCustomerAndRecords(customerId)
            result.onSuccess {
                _messages.emit("Customer deleted")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not delete customer")
            }
        }
    }

    fun setDailyRate(
        dateKey: String,
        ratePerLiter: Double,
        morningRate: Double?,
        eveningRate: Double?,
        note: String?,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.setDailyRate(dateKey, ratePerLiter, morningRate, eveningRate, note)
            result.onSuccess {
                _messages.emit("Rate updated for ${FormatUtils.formatShortDate(dateKey)} ✓")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not save daily rate")
            }
        }
    }

    fun saveMilkEntry(
        customer: Customer,
        dateKey: String,
        shift: MilkShift,
        liters: Double,
        ratePerLiter: Double,
        note: String? = null,
        silent: Boolean = false,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.upsertMilkEntry(customer, dateKey, shift, liters, ratePerLiter, note)
            result.onSuccess {
                if (!silent) _messages.emit("Saved ${FormatUtils.formatLiters(liters)} for ${customer.name}")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not save entry")
            }
        }
    }

    fun fillDefaultEntries(data: DairyDataSnapshot, dateKey: String, shift: MilkShift) {
        viewModelScope.launch {
            val activeCustomers = data.customers.filter { it.active }
            if (activeCustomers.isEmpty()) {
                _messages.emit("Add customers first")
                return@launch
            }
            var count = 0
            for (customer in activeCustomers) {
                val entryId = "${dateKey}_${shift.name}_${customer.id}"
                val alreadyExists = data.entries.any { it.id == entryId }
                val defaultLiters = if (shift == MilkShift.MORNING) {
                    customer.defaultMorningLiters
                } else {
                    customer.defaultEveningLiters
                }
                if (!alreadyExists && defaultLiters > 0.0) {
                    val rate = effectiveRateForDate(data, dateKey, customer, shift)
                    val res = repository.upsertMilkEntry(customer, dateKey, shift, defaultLiters, rate)
                    if (res.isSuccess) count++
                }
            }
            _messages.emit(
                if (count > 0) "Filled $count default entries ✓"
                else "All default entries are already saved"
            )
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteEntry(entryId)
            result.onSuccess {
                _messages.emit("Entry removed")
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not delete entry")
            }
        }
    }

    fun recordPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        dateKey: String,
        referenceId: String?,
        note: String?,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.recordPayment(customer, amount, method, dateKey, referenceId, note)
            result.onSuccess {
                _messages.emit("Payment ${FormatUtils.formatRupees(amount)} recorded ✓")
                onDone()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not save payment")
            }
        }
    }

    fun deletePayment(paymentId: String) {
        viewModelScope.launch {
            val result = repository.deletePayment(paymentId)
            result.onSuccess {
                _messages.emit("Payment deleted")
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not delete payment")
            }
        }
    }

    suspend fun wipeAllUserData(): Result<Unit> = repository.deleteAllUserData()

    private companion object {
        const val TAG = "MilkLedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
