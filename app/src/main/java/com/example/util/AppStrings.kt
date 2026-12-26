package com.example.util

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.LanguageMode

data class AppStrings(
    val mode: LanguageMode,
) {
    private fun t(hi: String, en: String): String = when (mode) {
        LanguageMode.HI -> hi
        LanguageMode.EN -> en
        LanguageMode.BOTH -> "$en • $hi"
    }

    private fun tShort(hi: String, en: String): String = when (mode) {
        LanguageMode.HI -> hi
        LanguageMode.EN -> en
        LanguageMode.BOTH -> en
    }

    val appTitle get() = when (mode) {
        LanguageMode.HI -> "दूध का हिसाब"
        LanguageMode.EN -> "Milk Ledger"
        LanguageMode.BOTH -> "Milk Ledger • दूध का हिसाब"
    }

    val navHome get() = when (mode) {
        LanguageMode.HI -> "होम"
        LanguageMode.EN -> "Home"
        LanguageMode.BOTH -> "Home"
    }

    val navEntry get() = when (mode) {
        LanguageMode.HI -> "एंट्री"
        LanguageMode.EN -> "Entry"
        LanguageMode.BOTH -> "Entry"
    }

    val navCustomers get() = when (mode) {
        LanguageMode.HI -> "ग्राहक"
        LanguageMode.EN -> "Customers"
        LanguageMode.BOTH -> "Customers"
    }

    val navReports get() = when (mode) {
        LanguageMode.HI -> "रिपोर्ट"
        LanguageMode.EN -> "Reports"
        LanguageMode.BOTH -> "Reports"
    }

    val signInTitle get() = t("डेयरी का आसान ऑनलाइन हिसाब", "Smart Dairy Accounting")
    val signInSubtitle get() = when (mode) {
        LanguageMode.HI -> "रोजाना सुबह-शाम दूध की एंट्री, ग्राहक का बकाया, पेमेंट और WhatsApp PDF बिल — 100% विज्ञापन-मुक्त।"
        LanguageMode.EN -> "Track daily morning & evening milk entries, customer balances, payments, and WhatsApp PDF bills — 100% ad-free."
        LanguageMode.BOTH -> "रोजाना दूध का हिसाब, बकाया, पेमेंट और WhatsApp PDF बिल — 100% Ad-Free & Cloud Synced."
    }

    val signInWithGoogle get() = when (mode) {
        LanguageMode.HI -> "Google से साइन इन करें"
        LanguageMode.EN -> "Sign in with Google"
        LanguageMode.BOTH -> "Sign in with Google • साइन इन"
    }

    val adFreeBadge get() = t("विज्ञापन मुक्त", "100% Ad-Free")
    val cloudSyncBadge get() = t("ऑनलाइन सुरक्षित बैकअप", "Secure Cloud Sync")
    val whatsappPdfBadge get() = t("WhatsApp व PDF बिल", "WhatsApp & PDF Bills")
    val rateHistoryBadge get() = t("पुराना रेट सुरक्षित", "Locked Rate History")

    val todayMilk get() = t("आज का दूध", "Today's Milk")
    val totalCustomers get() = t("कुल ग्राहक", "Customers")
    val monthlyBill get() = t("मासिक बिल", "Monthly Bill")
    val pendingAmount get() = t("बाकी राशि", "Pending Due")
    val collectedAmount get() = t("जमा राशि", "Collected")
    val morning get() = when (mode) {
        LanguageMode.HI -> "सुबह"
        LanguageMode.EN -> "Morning"
        LanguageMode.BOTH -> "Morning / सुबह"
    }
    val evening get() = when (mode) {
        LanguageMode.HI -> "शाम"
        LanguageMode.EN -> "Evening"
        LanguageMode.BOTH -> "Evening / शाम"
    }
    val morningShort get() = tShort("सुबह", "Morning")
    val eveningShort get() = tShort("शाम", "Evening")
    val quickActions get() = t("त्वरित कार्य", "Quick Actions")
    val dailyEntry get() = t("दैनिक एंट्री", "Daily Entry")
    val addCustomer get() = t("नया ग्राहक", "Add Customer")
    val recordPayment get() = t("पेमेंट जोड़ें", "Record Payment")
    val topPending get() = t("बाकी पेमेंट वाले ग्राहक", "Top Pending Dues")
    val viewAll get() = tShort("सभी देखें", "View all")

    val rateLabel get() = t("आज का रेट", "Effective Rate")
    val changeRate get() = tShort("रेट बदलें", "Edit Rate")
    val fillDefaults get() = tShort("डिफ़ॉल्ट भरें", "Fill Defaults")
    val noCustomersTitle get() = t("अभी कोई ग्राहक नहीं है", "No customers yet")
    val noCustomersHint get() = when (mode) {
        LanguageMode.HI -> "अपना पहला ग्राहक जोड़ने के लिए नीचे '+' बटन दबाएं और रोजाना दूध का हिसाब शुरू करें।"
        LanguageMode.EN -> "Tap the + button to add your first customer and start tracking daily milk deliveries."
        LanguageMode.BOTH -> "पहला ग्राहक जोड़ने के लिए '+' दबाएं और रोजाना दूध का हिसाब शुरू करें।"
    }
    val searchCustomers get() = t("ग्राहक खोजें...", "Search customers...")

    val save get() = tShort("सहेजें", "Save")
    val cancel get() = tShort("रद्द करें", "Cancel")
    val delete get() = tShort("हटाएं", "Delete")
    val edit get() = tShort("बदलें", "Edit")

    val customerName get() = t("ग्राहक का नाम", "Customer Name")
    val mobileNumber get() = t("मोबाइल नंबर", "Mobile Number")
    val address get() = t("पता", "Address")
    val defaultMorningLiters get() = t("सुबह दूध (लीटर)", "Default Morning (L)")
    val defaultEveningLiters get() = t("शाम दूध (लीटर)", "Default Evening (L)")
    val customRateOptional get() = t("विशेष रेट ₹/L (वैकल्पिक)", "Custom Rate ₹/L (Optional)")
    val rateNote get() = when (mode) {
        LanguageMode.HI -> "नोट: रेट बदलने से पुरानी एंट्री का रेट नहीं बदलेगा।"
        LanguageMode.EN -> "Note: Changing rate only affects new entries. Past entries keep their saved rate."
        LanguageMode.BOTH -> "Note: रेट बदलने से पुरानी एंट्री का पुराना रेट सुरक्षित रहेगा।"
    }

    val whatsappBill get() = t("WhatsApp बिल", "WhatsApp Bill")
    val pdfInvoice get() = t("PDF इनवॉइस", "PDF Invoice")
    val paymentHistory get() = t("पेमेंट इतिहास", "Payment History")
    val entriesHistory get() = t("दूध एंट्री", "Milk Entries")
    val monthlyReport get() = t("मासिक रिपोर्ट", "Monthly Report")
    val deliveryDays get() = t("कुल दिन", "Delivery Days")
    val totalLiters get() = t("कुल लीटर", "Total Liters")

    val settings get() = t("सेटिंग्स", "Settings")
    val dairyProfile get() = t("डेयरी प्रोफाइल", "Dairy Profile")
    val dairyName get() = t("डेयरी का नाम", "Dairy Name")
    val ownerName get() = t("मालिक का नाम", "Owner Name")
    val upiId get() = t("UPI ID (बिल के लिए)", "UPI ID (for bills)")
    val defaultFixedRate get() = t("डिफ़ॉल्ट फिक्स रेट (₹/L)", "Default Fixed Rate (₹/L)")
    val language get() = t("भाषा", "Language")
    val rateSettingMode get() = t("रेट विकल्प", "Rate Mode")
    val entryShiftMode get() = t("दूध एंट्री समय", "Entry Shifts")
    val privacyPolicy get() = t("गोपनीयता नीति", "Privacy Policy")
    val signOut get() = t("साइन आउट", "Sign Out")
    val deleteAccount get() = t("अकाउंट और डेटा हटाएं", "Delete Account & Data")
    val deleteAccountWarning get() = when (mode) {
        LanguageMode.HI -> "इससे आपके सभी ग्राहक, दूध एंट्री, पेमेंट और अकाउंट स्थायी रूप से हट जाएंगे। इसे वापस नहीं किया जा सकता।"
        LanguageMode.EN -> "This will permanently delete all your customers, milk entries, payments, and account. This cannot be undone."
        LanguageMode.BOTH -> "इससे सभी ग्राहक, एंट्री, पेमेंट और आपका अकाउंट स्थायी रूप से हट जाएगा। This cannot be undone."
    }

    fun buildWhatsAppMessage(
        dairyName: String,
        customerName: String,
        monthLabel: String,
        totalLiters: Double,
        monthBill: Double,
        previousBalance: Double,
        monthPaid: Double,
        finalBalance: Double,
        upiId: String,
    ): String {
        val litersText = FormatUtils.formatLiters(totalLiters)
        val billText = FormatUtils.formatRupees(monthBill)
        val prevText = FormatUtils.formatRupees(previousBalance)
        val paidText = FormatUtils.formatRupees(monthPaid)
        val dueOrAdvEn = if (finalBalance < -0.01) {
            "Advance Credit: ${FormatUtils.formatRupees(-finalBalance)}"
        } else {
            "Remaining Balance: ${FormatUtils.formatRupees(finalBalance.coerceAtLeast(0.0))}"
        }
        val dueOrAdvHi = if (finalBalance < -0.01) {
            "एडवांस क्रेडिट: ${FormatUtils.formatRupees(-finalBalance)}"
        } else {
            "बाकी राशि: ${FormatUtils.formatRupees(finalBalance.coerceAtLeast(0.0))}"
        }
        val upiLineHi = if (upiId.isNotBlank()) "\nUPI से भुगतान करें: $upiId" else ""
        val upiLineEn = if (upiId.isNotBlank()) "\nPay via UPI: $upiId" else ""

        return when (mode) {
            LanguageMode.HI ->
                "नमस्ते $customerName जी,\n$dairyName से आपका $monthLabel का दूध बिल तैयार है:\n• कुल दूध: $litersText\n• महीने का बिल: $billText\n• पिछला बकाया: $prevText\n• जमा भुगतान: $paidText\n• $dueOrAdvHi$upiLineHi\nहमारी डेयरी सेवा चुनने के लिए धन्यवाद!"
            LanguageMode.EN ->
                "Namaste $customerName,\nYour $dairyName monthly bill is ready.\nBilling Month: $monthLabel\nTotal Milk: $litersText\nMilk Charges: $billText\nPrevious Balance: $prevText\nPayment Received: $paidText\n$dueOrAdvEn$upiLineEn\nThank you for choosing our dairy service."
            LanguageMode.BOTH ->
                "Namaste $customerName जी ($dairyName),\nYour Milk Ledger monthly bill is ready.\nBilling Month: $monthLabel\nTotal Milk: $litersText\nMilk Charges: $billText\nPrevious Balance: $prevText\nPayment Received: $paidText\n$dueOrAdvEn$upiLineEn\nधन्यवाद / Thank you!"
        }
    }
}

val LocalAppStrings = staticCompositionLocalOf { AppStrings(LanguageMode.BOTH) }
