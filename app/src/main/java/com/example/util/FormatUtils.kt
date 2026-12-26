package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object FormatUtils {
    private val inrLocale = Locale("en", "IN")

    private val dateKeyFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val monthKeyFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US)
    }

    private val displayDateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", Locale.US)
    }

    private val displayShortDateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM", Locale.US)
    }

    private val displayMonthFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.US)
    }

    fun todayDateKey(): String = dateKeyFormat.get()!!.format(Date())

    fun currentMonthKey(): String = monthKeyFormat.get()!!.format(Date())

    fun monthKeyFromDateKey(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else currentMonthKey()

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { dateKeyFormat.get()!!.parse(dateKey) }.getOrNull() ?: Date()
        cal.time = parsed
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return dateKeyFormat.get()!!.format(cal.time)
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { monthKeyFormat.get()!!.parse(monthKey) }.getOrNull() ?: Date()
        cal.time = parsed
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return monthKeyFormat.get()!!.format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        val parsed = runCatching { dateKeyFormat.get()!!.parse(dateKey) }.getOrNull() ?: return dateKey
        return displayDateFormat.get()!!.format(parsed)
    }

    fun formatShortDate(dateKey: String): String {
        val parsed = runCatching { dateKeyFormat.get()!!.parse(dateKey) }.getOrNull() ?: return dateKey
        return displayShortDateFormat.get()!!.format(parsed)
    }

    fun formatDisplayMonth(monthKey: String): String {
        val parsed = runCatching { monthKeyFormat.get()!!.parse(monthKey) }.getOrNull() ?: return monthKey
        return displayMonthFormat.get()!!.format(parsed)
    }

    fun formatRupees(amount: Double): String {
        val rounded = (amount * 100.0).roundToLong() / 100.0
        val hasFraction = kotlin.math.abs(rounded - rounded.toLong()) > 0.005
        val fmt = NumberFormat.getCurrencyInstance(inrLocale).apply {
            maximumFractionDigits = if (hasFraction) 2 else 0
            minimumFractionDigits = if (hasFraction) 2 else 0
        }
        return fmt.format(rounded).replace("INR", "₹").replace("Rs.", "₹").trim()
    }

    fun formatLiters(liters: Double): String {
        val rounded = (liters * 100.0).roundToLong() / 100.0
        val isWhole = kotlin.math.abs(rounded - rounded.toLong()) < 0.005
        return if (isWhole) {
            "${rounded.toLong()} L"
        } else {
            val formatted = String.format(Locale.US, "%.2f", rounded)
                .trimEnd('0')
                .trimEnd('.')
            "$formatted L"
        }
    }

    fun formatNumberClean(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (kotlin.math.abs(rounded - rounded.toLong()) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun sanitizePhoneForWhatsApp(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun isValidDateKey(dateKey: String): Boolean =
        Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)
}
