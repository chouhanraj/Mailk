package com.example

import com.example.data.BillingCalculator
import com.example.data.Customer
import com.example.data.MilkEntry
import com.example.data.MilkShift
import com.example.data.Payment
import com.example.data.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingCalculatorTest {

    private val rahul = Customer(
        id = "cust_rahul",
        customerCode = "ML-001",
        name = "Rahul Sharma",
        phone = "9876543210",
        defaultMorningLiters = 1.0,
        defaultEveningLiters = 1.0,
    )

    @Test
    fun rahulSharmaMonthlyBill_withPreviousBalanceAndPartialPayment() {
        // Previous month (2026-10): ₹1,500 milk - ₹1,000 paid = ₹500 previous balance
        val entries = listOf(
            MilkEntry(
                id = "e_prev",
                customerId = rahul.id,
                dateKey = "2026-10-31",
                monthKey = "2026-10",
                shift = MilkShift.MORNING.name,
                liters = 25.0,
                ratePerLiter = 60.0,
                amount = 1500.0,
            ),
            // Current month (2026-11): 60L × ₹60 = ₹3,600 (30L morning + 30L evening)
            MilkEntry(
                id = "e_m",
                customerId = rahul.id,
                dateKey = "2026-11-01",
                monthKey = "2026-11",
                shift = MilkShift.MORNING.name,
                liters = 30.0,
                ratePerLiter = 60.0,
                amount = 1800.0,
            ),
            MilkEntry(
                id = "e_e",
                customerId = rahul.id,
                dateKey = "2026-11-01",
                monthKey = "2026-11",
                shift = MilkShift.EVENING.name,
                liters = 30.0,
                ratePerLiter = 60.0,
                amount = 1800.0,
            ),
        )
        val payments = listOf(
            Payment(
                id = "p_prev",
                customerId = rahul.id,
                amount = 1000.0,
                method = PaymentMethod.CASH.name,
                dateKey = "2026-10-30",
                monthKey = "2026-10",
            ),
            Payment(
                id = "p_curr",
                customerId = rahul.id,
                amount = 2000.0,
                method = PaymentMethod.UPI.name,
                dateKey = "2026-11-15",
                monthKey = "2026-11",
            ),
        )

        val summary = BillingCalculator.calculateCustomerMonthlySummary(
            customer = rahul,
            monthKey = "2026-11",
            allEntries = entries,
            allPayments = payments,
        )

        assertEquals(30.0, summary.morningLiters, 0.001)
        assertEquals(30.0, summary.eveningLiters, 0.001)
        assertEquals(60.0, summary.totalLiters, 0.001)
        assertEquals(1, summary.deliveryDays)
        assertEquals(500.0, summary.previousBalance, 0.001)
        assertEquals(3600.0, summary.totalBilled, 0.001)
        assertEquals(2000.0, summary.totalPaid, 0.001)
        assertEquals(2100.0, summary.finalBalance, 0.001)
        assertEquals(2100.0, summary.amountDue, 0.001)
        assertEquals(0.0, summary.advanceCredit, 0.001)
        assertEquals("INV-202611-001", summary.invoiceNumber)
    }

    @Test
    fun midMonthRateChange_preservesEachEntryStoredAmount() {
        val entries = listOf(
            MilkEntry(
                id = "e1",
                customerId = rahul.id,
                dateKey = "2026-11-01",
                monthKey = "2026-11",
                shift = MilkShift.MORNING.name,
                liters = 2.0,
                ratePerLiter = 60.0,
                amount = BillingCalculator.calculateEntryAmount(2.0, 60.0),
            ),
            MilkEntry(
                id = "e2",
                customerId = rahul.id,
                dateKey = "2026-11-16",
                monthKey = "2026-11",
                shift = MilkShift.MORNING.name,
                liters = 2.0,
                ratePerLiter = 65.0,
                amount = BillingCalculator.calculateEntryAmount(2.0, 65.0),
            ),
        )

        val summary = BillingCalculator.calculateCustomerMonthlySummary(
            customer = rahul,
            monthKey = "2026-11",
            allEntries = entries,
            allPayments = emptyList(),
        )

        assertEquals(4.0, summary.totalLiters, 0.001)
        assertEquals(250.0, summary.totalBilled, 0.001) // 120 + 130
        assertEquals(2, summary.deliveryDays)
        assertEquals(250.0, summary.finalBalance, 0.001)
    }

    @Test
    fun overpayment_reportsAdvanceCreditAndZeroAmountDue() {
        val entries = listOf(
            MilkEntry(
                id = "e1",
                customerId = rahul.id,
                dateKey = "2026-11-01",
                monthKey = "2026-11",
                shift = MilkShift.MORNING.name,
                liters = 10.0,
                ratePerLiter = 60.0,
                amount = 600.0,
            ),
        )
        val payments = listOf(
            Payment(
                id = "p1",
                customerId = rahul.id,
                amount = 1000.0,
                method = PaymentMethod.BANK_TRANSFER.name,
                dateKey = "2026-11-05",
                monthKey = "2026-11",
                referenceId = "UTR123456789",
            ),
        )

        val summary = BillingCalculator.calculateCustomerMonthlySummary(
            customer = rahul,
            monthKey = "2026-11",
            allEntries = entries,
            allPayments = payments,
        )

        assertEquals(-400.0, summary.finalBalance, 0.001)
        assertEquals(0.0, summary.amountDue, 0.001)
        assertEquals(400.0, summary.advanceCredit, 0.001)
    }

    @Test
    fun calculateEntryAmount_roundsToTwoDecimalPlaces() {
        assertEquals(93.75, BillingCalculator.calculateEntryAmount(1.5, 62.5), 0.0001)
        assertEquals(21.66, BillingCalculator.calculateEntryAmount(0.3333, 65.0), 0.0001)
        assertEquals(21.67, BillingCalculator.calculateEntryAmount(0.3334, 65.0), 0.0001)
    }
}
