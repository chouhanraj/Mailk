package com.example.data

import com.example.util.FormatUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MilkLedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeSettings(uid: String): Flow<DairySettings?> = flow {
        val path = "users/$uid/settings/dairy"
        emitAll(
            userDoc(uid).collection("settings").document("dairy")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(DairySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomers(uid: String): Flow<List<Customer>> = flow {
        val path = "users/$uid/customers"
        emitAll(
            userDoc(uid).collection("customers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDailyRates(uid: String): Flow<List<DailyRate>> = flow {
        val path = "users/$uid/dailyRates"
        emitAll(
            userDoc(uid).collection("dailyRates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyRate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeEntries(uid: String): Flow<List<MilkEntry>> = flow {
        val path = "users/$uid/entries"
        emitAll(
            userDoc(uid).collection("entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MilkEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePayments(uid: String): Flow<List<Payment>> = flow {
        val path = "users/$uid/payments"
        emitAll(
            userDoc(uid).collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun saveSettings(
        dairyName: String,
        ownerName: String,
        phone: String,
        upiId: String,
        defaultRate: Double,
        rateMode: RateMode,
        entryMode: EntryMode,
        languageMode: LanguageMode,
    ): Result<Unit> {
        var path = "users/unknown/settings/dairy"
        return try {
            val uid = requireUserId()
            require(dairyName.trim().length in 1..80) { "Dairy name must be 1-80 characters." }
            require(defaultRate > 0 && defaultRate <= 1000) { "Rate must be between 1 and 1000." }
            val docRef = userDoc(uid).collection("settings").document("dairy")
            path = docRef.path
            val snap = docRef.get().await()
            val cleanDairyName = dairyName.trim()
            val cleanOwner = ownerName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanUpi = upiId.trim().take(80)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "dairyName" to cleanDairyName,
                        "ownerName" to cleanOwner,
                        "phone" to cleanPhone,
                        "upiId" to cleanUpi,
                        "defaultRate" to FormatUtils.round2(defaultRate),
                        "rateMode" to rateMode.name,
                        "entryMode" to entryMode.name,
                        "languageMode" to languageMode.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dairyName" to cleanDairyName,
                        "ownerName" to cleanOwner,
                        "phone" to cleanPhone,
                        "upiId" to cleanUpi,
                        "defaultRate" to FormatUtils.round2(defaultRate),
                        "rateMode" to rateMode.name,
                        "entryMode" to entryMode.name,
                        "languageMode" to languageMode.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomer(
        name: String,
        phone: String,
        email: String?,
        address: String,
        joiningDate: String,
        notes: String?,
        defaultMorningLiters: Double,
        defaultEveningLiters: Double,
        customRatePerLiter: Double?,
        customerCode: String,
    ): Result<String> {
        var path = "users/unknown/customers"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 1..80) { "Customer name is required." }
            require(defaultMorningLiters in 0.0..200.0) { "Invalid morning liters." }
            require(defaultEveningLiters in 0.0..200.0) { "Invalid evening liters." }
            if (customRatePerLiter != null) {
                require(customRatePerLiter > 0 && customRatePerLiter <= 1000) { "Custom rate must be 1–1000." }
            }
            val cleanJoining = joiningDate.takeIf { FormatUtils.isValidDateKey(it) }
                ?: FormatUtils.todayDateKey()
            val cleanEmail = email?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val docRef = userDoc(uid).collection("customers").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "customerCode" to customerCode.trim().take(30).takeIf { it.isNotEmpty() },
                "name" to name.trim(),
                "phone" to phone.trim().take(20),
                "email" to cleanEmail,
                "address" to address.trim().take(200),
                "joiningDate" to cleanJoining,
                "notes" to cleanNotes,
                "defaultMorningLiters" to FormatUtils.round2(defaultMorningLiters),
                "defaultEveningLiters" to FormatUtils.round2(defaultEveningLiters),
                "customRatePerLiter" to customRatePerLiter?.let { FormatUtils.round2(it) },
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(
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
    ): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            val uid = requireUserId()
            require(customerId.isNotBlank()) { "Customer ID is required." }
            require(name.trim().length in 1..80) { "Customer name is required." }
            require(defaultMorningLiters in 0.0..200.0) { "Invalid morning liters." }
            require(defaultEveningLiters in 0.0..200.0) { "Invalid evening liters." }
            if (customRatePerLiter != null) {
                require(customRatePerLiter > 0 && customRatePerLiter <= 1000) { "Custom rate must be 1–1000." }
            }
            val docRef = userDoc(uid).collection("customers").document(customerId)
            path = docRef.path
            val cleanEmail = email?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val cleanJoining = joiningDate?.takeIf { FormatUtils.isValidDateKey(it) }
            val payload = mutableMapOf<String, Any>(
                "name" to name.trim(),
                "phone" to phone.trim().take(20),
                "address" to address.trim().take(200),
                "defaultMorningLiters" to FormatUtils.round2(defaultMorningLiters),
                "defaultEveningLiters" to FormatUtils.round2(defaultEveningLiters),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            payload["customRatePerLiter"] = customRatePerLiter?.let { FormatUtils.round2(it) } ?: FieldValue.delete()
            payload["email"] = cleanEmail ?: FieldValue.delete()
            payload["notes"] = cleanNotes ?: FieldValue.delete()
            if (cleanJoining != null) {
                payload["joiningDate"] = cleanJoining
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomerAndRecords(customerId: String): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/customers/$customerId"
            val entries = userDoc(uid).collection("entries")
                .whereEqualTo("customerId", customerId).get().await()
            val payments = userDoc(uid).collection("payments")
                .whereEqualTo("customerId", customerId).get().await()
            val refs = buildList {
                addAll(entries.documents.map { it.reference })
                addAll(payments.documents.map { it.reference })
                add(userDoc(uid).collection("customers").document(customerId))
            }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setDailyRate(
        dateKey: String,
        ratePerLiter: Double,
        morningRate: Double?,
        eveningRate: Double?,
        note: String?,
    ): Result<Unit> {
        var path = "users/unknown/dailyRates/$dateKey"
        return try {
            val uid = requireUserId()
            require(FormatUtils.isValidDateKey(dateKey)) { "Invalid date key." }
            require(ratePerLiter > 0 && ratePerLiter <= 1000) { "Rate must be between 1 and 1000." }
            if (morningRate != null) require(morningRate in 1.0..1000.0) { "Morning rate must be 1–1000." }
            if (eveningRate != null) require(eveningRate in 1.0..1000.0) { "Evening rate must be 1–1000." }
            val docRef = userDoc(uid).collection("dailyRates").document(dateKey)
            path = docRef.path
            val snap = docRef.get().await()
            val cleanNote = note?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            if (snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "ratePerLiter" to FormatUtils.round2(ratePerLiter),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                payload["morningRate"] = morningRate?.let { FormatUtils.round2(it) } ?: FieldValue.delete()
                payload["eveningRate"] = eveningRate?.let { FormatUtils.round2(it) } ?: FieldValue.delete()
                payload["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(payload).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "ratePerLiter" to FormatUtils.round2(ratePerLiter),
                    "morningRate" to morningRate?.let { FormatUtils.round2(it) },
                    "eveningRate" to eveningRate?.let { FormatUtils.round2(it) },
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMilkEntry(
        customer: Customer,
        dateKey: String,
        shift: MilkShift,
        liters: Double,
        ratePerLiter: Double,
        note: String? = null,
    ): Result<Unit> {
        val entryId = "${dateKey}_${shift.name}_${customer.id}"
        var path = "users/unknown/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(FormatUtils.isValidDateKey(dateKey)) { "Invalid date." }
            require(liters in 0.0..500.0) { "Liters must be between 0 and 500." }
            require(ratePerLiter > 0 && ratePerLiter <= 1000) { "Rate must be between 1 and 1000." }
            val docRef = userDoc(uid).collection("entries").document(entryId)
            path = docRef.path
            val snap = docRef.get().await()
            val cleanLiters = FormatUtils.round2(liters)
            val cleanRate = FormatUtils.round2(ratePerLiter)
            val amount = BillingCalculator.calculateEntryAmount(cleanLiters, cleanRate)
            val cleanNote = note?.trim()?.take(120)?.takeIf { it.isNotEmpty() }

            if (snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "customerName" to customer.name.trim().take(80),
                    "liters" to cleanLiters,
                    "ratePerLiter" to cleanRate,
                    "amount" to amount,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                payload["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(payload).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "customerId" to customer.id,
                    "customerName" to customer.name.trim().take(80),
                    "dateKey" to dateKey,
                    "monthKey" to FormatUtils.monthKeyFromDateKey(dateKey),
                    "shift" to shift.name,
                    "liters" to cleanLiters,
                    "ratePerLiter" to cleanRate,
                    "amount" to amount,
                    "note" to cleanNote,
                    "edited" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(entryId: String): Result<Unit> {
        var path = "users/unknown/entries/$entryId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("entries").document(entryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        dateKey: String,
        referenceId: String?,
        note: String?,
    ): Result<Unit> {
        var path = "users/unknown/payments"
        return try {
            val uid = requireUserId()
            require(amount > 0 && amount <= 1_000_000) { "Amount must be greater than 0." }
            require(FormatUtils.isValidDateKey(dateKey)) { "Invalid date." }
            val docRef = userDoc(uid).collection("payments").document()
            path = docRef.path
            val cleanRef = referenceId?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val cleanNote = note?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "customerId" to customer.id,
                "customerName" to customer.name.trim().take(80),
                "amount" to FormatUtils.round2(amount),
                "method" to method.name,
                "dateKey" to dateKey,
                "monthKey" to FormatUtils.monthKeyFromDateKey(dateKey),
                "referenceId" to cleanRef,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> {
        var path = "users/unknown/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("payments").document(paymentId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val subCollections = listOf("entries", "payments", "dailyRates", "customers", "settings")
            val allRefs = mutableListOf<DocumentReference>()
            for (name in subCollections) {
                val snap = userDoc(uid).collection(name).get().await()
                allRefs.addAll(snap.documents.map { it.reference })
            }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
