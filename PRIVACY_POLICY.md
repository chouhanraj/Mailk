# Privacy Policy — Milk Ledger

**Effective Date:** December 26, 2026  
**Application:** Milk Ledger (`दूध का हिसाब`)  
**Package ID:** `com.aistudio.milkledger.kvhprn`

Milk Ledger is a 100% ad-free dairy management and billing application designed to help dairy owners track customers, daily milk deliveries, rates, payments, and monthly invoices.

## 1. Advertising & Tracking
- Milk Ledger contains **no advertisements**, **no AdMob or third-party ad SDKs**, and **no behavioral tracking or analytics SDKs**.
- We do **not** sell, rent, or trade your data or your customers' data.

## 2. Information We Store
When you sign in with Google Sign-In, the app stores only the data you enter to operate your dairy ledger:
- **Account Information:** Your Google account email address and Firebase user ID (used solely to authenticate and isolate your private ledger).
- **Dairy Profile:** Dairy name, owner name, phone number, UPI ID (for displaying payment instructions on bills), default milk rate, and language/shift preferences.
- **Customer Records:** Customer code, name, phone number, optional email, address, joining date, notes, default morning/evening quantities, and optional custom rate.
- **Daily Milk Entries & Payments:** Delivery dates, shifts, liters, locked rate per liter, calculated amounts, edit flag, payment amount, payment method (`CASH`, `UPI`, `BANK_TRANSFER`, `OTHER`), optional transaction/UTR reference ID, and notes.

## 3. Permissions Used
- **Internet Access (`INTERNET`):** Required for Google Sign-In and syncing your ledger with Firebase cloud storage.
- No broad storage, contacts, SMS, call log, or background location permissions are requested.

## 4. Data Security & Isolation
- All data is transmitted over encrypted HTTPS/TLS connections to Google Firebase.
- Security rules enforce strict per-account ownership so only your authenticated account can read or modify your dairy records.

## 5. Sharing Features (PDF / CSV / WhatsApp)
- Monthly invoices (PDF), summary reports (CSV), and WhatsApp bill texts are generated **on your device** and shared only when you explicitly tap a share button using Android's standard share sheet.

## 6. Data Retention & Account Deletion
- You may permanently delete all of your dairy records and account at any time inside the app via **Settings → Privacy & Account → Delete Account**.
- Deleting your account removes your dairy settings, customers, milk entries, daily rates, payments, and Firebase Authentication profile.

## 7. Contact
Before publishing on Google Play, replace this placeholder with your support email address and host this document on a public HTTPS URL for the Play Console listing.

- **Support Email:** `support@example-dairy-app.invalid`
