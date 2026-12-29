package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.FinanceEntry
import com.example.data.models.PlannerDateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(private val db: FirebaseFirestore) : FinanceDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Creator Finance.")

    override fun observeEntries(userId: String): Flow<List<FinanceEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/financeEntries"
        emitAll(
            db.collection("users").document(userId).collection("financeEntries")
                .orderBy("entryDate", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createEntry(entry: FinanceEntry): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/financeEntries"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("financeEntries").document()
            docPath = docRef.path
            docRef.set(normalizePayload(uid, entry, isCreate = true)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateEntry(entryId: String, entry: FinanceEntry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/financeEntries/$entryId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("financeEntries").document(entryId)
            docPath = docRef.path
            docRef.update(normalizePayload(uid, entry, isCreate = false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/financeEntries/$entryId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("financeEntries").document(entryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun normalizePayload(uid: String, e: FinanceEntry, isCreate: Boolean): Map<String, Any> {
        val title = e.title.trim().take(160)
        require(title.isNotEmpty()) { "Entry title is required." }
        val type = if (e.entryType == "Expense") "Expense" else "Income"
        val currency = if (e.currencyCode in AppPreferencesRepository.SUPPORTED_CURRENCIES) e.currencyCode else "INR"
        val date = e.entryDate.trim().takeIf { dateRegex.matches(it) } ?: PlannerDateUtils.todayIso()
        val status = when {
            e.paymentStatus in listOf("Received", "Pending", "Paid") -> e.paymentStatus
            type == "Expense" -> "Paid"
            else -> "Received"
        }

        val map = mutableMapOf<String, Any>(
            "entryType" to type,
            "title" to title,
            "category" to e.category.trim().ifEmpty { "Other" }.take(60),
            "amount" to e.amount.coerceIn(0.0, 1_000_000_000.0),
            "currencyCode" to currency,
            "entryDate" to date,
            "paymentStatus" to status,
            "counterparty" to e.counterparty.trim().take(120),
            "notes" to e.notes.trim().take(1000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!e.linkedDealId.isNullOrBlank()) {
            map["linkedDealId"] = e.linkedDealId.trim().take(128)
        }
        if (isCreate) {
            map["userId"] = uid
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}
