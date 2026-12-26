package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RateMode(val labelEn: String, val labelHi: String) {
    BOTH("Fixed + Daily", "फिक्स + दैनिक"),
    FIXED("Fixed Rate", "फिक्स रेट"),
    DAILY("Daily Rate", "दैनिक रेट");

    companion object {
        fun safeFrom(raw: String?): RateMode =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class EntryMode(val labelEn: String, val labelHi: String) {
    BOTH("Morning + Evening", "सुबह + शाम"),
    MORNING("Morning Only", "सिर्फ सुबह"),
    EVENING("Evening Only", "सिर्फ शाम");

    companion object {
        fun safeFrom(raw: String?): EntryMode =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class LanguageMode(val shortLabel: String, val displayLabel: String) {
    BOTH("HI+EN", "हिंदी + English"),
    HI("हिंदी", "हिंदी"),
    EN("EN", "English");

    companion object {
        fun safeFrom(raw: String?): LanguageMode =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class MilkShift(val labelEn: String, val labelHi: String) {
    MORNING("Morning", "सुबह"),
    EVENING("Evening", "शाम");

    companion object {
        fun safeFrom(raw: String?): MilkShift =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class PaymentMethod(val labelEn: String, val labelHi: String) {
    CASH("Cash", "नकद"),
    UPI("UPI", "UPI"),
    BANK_TRANSFER("Bank", "बैंक"),
    OTHER("Other", "अन्य");

    companion object {
        fun safeFrom(raw: String?): PaymentMethod = when (raw) {
            "ONLINE" -> BANK_TRANSFER
            else -> entries.firstOrNull { it.name == raw } ?: CASH
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DairySettings(
    @DocumentId val id: String = "dairy",
    val userId: String = "",
    val dairyName: String = "My Dairy",
    val ownerName: String = "",
    val phone: String = "",
    val upiId: String = "",
    val defaultRate: Double = 60.0,
    val rateMode: String = RateMode.BOTH.name,
    val entryMode: String = EntryMode.BOTH.name,
    val languageMode: String = LanguageMode.BOTH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRateMode: RateMode get() = RateMode.safeFrom(rateMode)
    val parsedEntryMode: EntryMode get() = EntryMode.safeFrom(entryMode)
    val parsedLanguageMode: LanguageMode get() = LanguageMode.safeFrom(languageMode)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerCode: String? = null,
    val name: String = "",
    val phone: String = "",
    val email: String? = null,
    val address: String = "",
    val joiningDate: String? = null,
    val notes: String? = null,
    val defaultMorningLiters: Double = 1.0,
    val defaultEveningLiters: Double = 0.0,
    val customRatePerLiter: Double? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val displayCode: String
        get() = customerCode?.takeIf { it.isNotBlank() }
            ?: "ML-${id.take(6).uppercase().ifBlank { "NEW" }}"
}

@Keep
@IgnoreExtraProperties
data class DailyRate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val ratePerLiter: Double = 60.0,
    val morningRate: Double? = null,
    val eveningRate: Double? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun rateForShift(shift: MilkShift): Double = when (shift) {
        MilkShift.MORNING -> morningRate?.takeIf { it > 0 } ?: ratePerLiter
        MilkShift.EVENING -> eveningRate?.takeIf { it > 0 } ?: ratePerLiter
    }
}

@Keep
@IgnoreExtraProperties
data class MilkEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val shift: String = MilkShift.MORNING.name,
    val liters: Double = 0.0,
    val ratePerLiter: Double = 60.0,
    val amount: Double = 0.0,
    val note: String? = null,
    val edited: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedShift: MilkShift get() = MilkShift.safeFrom(shift)
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val method: String = PaymentMethod.CASH.name,
    val dateKey: String = "",
    val monthKey: String = "",
    val referenceId: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedMethod: PaymentMethod get() = PaymentMethod.safeFrom(method)
}

data class CustomerMonthlySummary(
    val customer: Customer,
    val monthKey: String,
    val morningLiters: Double,
    val eveningLiters: Double,
    val totalLiters: Double,
    val deliveryDays: Int,
    val previousBalance: Double,
    val totalBilled: Double,
    val totalPaid: Double,
    val finalBalance: Double,
) {
    val invoiceNumber: String
        get() = "INV-${monthKey.replace("-", "")}-${customer.displayCode.removePrefix("ML-")}"
    val advanceCredit: Double
        get() = if (finalBalance < -0.01) -finalBalance else 0.0
    val amountDue: Double
        get() = if (finalBalance > 0.01) finalBalance else 0.0
    val allTimePending: Double
        get() = finalBalance
}

data class MonthlyOverview(
    val monthKey: String,
    val morningLiters: Double,
    val eveningLiters: Double,
    val totalLiters: Double,
    val totalBilled: Double,
    val totalPaid: Double,
    val totalPending: Double,
    val totalAdvance: Double,
    val cashCollected: Double,
    val upiCollected: Double,
    val bankCollected: Double,
    val otherCollected: Double,
    val customerSummaries: List<CustomerMonthlySummary>,
) {
    val onlineCollected: Double get() = bankCollected + otherCollected
}

object BillingCalculator {
    fun calculateCustomerMonthlySummary(
        customer: Customer,
        monthKey: String,
        allEntries: List<MilkEntry>,
        allPayments: List<Payment>,
    ): CustomerMonthlySummary {
        val cEntries = allEntries.filter { it.customerId == customer.id }
        val cPayments = allPayments.filter { it.customerId == customer.id }

        val prevEntries = cEntries.filter { it.monthKey < monthKey }
        val prevPayments = cPayments.filter { it.monthKey < monthKey }
        val previousBalance = prevEntries.sumOf { it.amount } - prevPayments.sumOf { it.amount }

        val monthEntries = cEntries.filter { it.monthKey == monthKey }
        val monthPayments = cPayments.filter { it.monthKey == monthKey }

        val morningLiters = monthEntries.filter { it.parsedShift == MilkShift.MORNING }.sumOf { it.liters }
        val eveningLiters = monthEntries.filter { it.parsedShift == MilkShift.EVENING }.sumOf { it.liters }
        val days = monthEntries.filter { it.liters > 0.0 }.map { it.dateKey }.distinct().size
        val monthBilled = monthEntries.sumOf { it.amount }
        val monthPaid = monthPayments.sumOf { it.amount }
        val finalBalance = previousBalance + monthBilled - monthPaid

        return CustomerMonthlySummary(
            customer = customer,
            monthKey = monthKey,
            morningLiters = morningLiters,
            eveningLiters = eveningLiters,
            totalLiters = morningLiters + eveningLiters,
            deliveryDays = days,
            previousBalance = previousBalance,
            totalBilled = monthBilled,
            totalPaid = monthPaid,
            finalBalance = finalBalance,
        )
    }

    fun calculateEntryAmount(liters: Double, ratePerLiter: Double): Double =
        Math.round(liters * ratePerLiter * 100.0) / 100.0
}
