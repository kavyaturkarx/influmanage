package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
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

class BrandDealRepository(private val db: FirebaseFirestore) : BrandDealDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Brand Deals.")

    override fun observeDeals(userId: String): Flow<List<BrandDeal>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/brandDeals"
        emitAll(
            db.collection("users").document(userId).collection("brandDeals")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BrandDeal::class.java,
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

    override suspend fun createDeal(deal: BrandDeal): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brandDeals"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("brandDeals").document()
            docPath = docRef.path
            docRef.set(normalizePayload(uid, deal, isCreate = true)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateDeal(dealId: String, deal: BrandDeal): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brandDeals/$dealId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("brandDeals").document(dealId)
            docPath = docRef.path
            docRef.update(normalizePayload(uid, deal, isCreate = false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateStage(dealId: String, stage: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brandDeals/$dealId"
        return try {
            val uid = requireUserId()
            val validStage = if (stage in BusinessOptions.dealStages) stage else "Inquiry"
            val docRef = db.collection("users").document(uid).collection("brandDeals").document(dealId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "stage" to validStage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordPayment(dealId: String, newTotalReceived: Double, markPaid: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brandDeals/$dealId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("brandDeals").document(dealId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "amountReceived" to newTotalReceived.coerceIn(0.0, 1_000_000_000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markPaid) {
                updates["stage"] = "Paid"
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDeal(dealId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brandDeals/$dealId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("brandDeals").document(dealId)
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

    private fun normalizePayload(uid: String, d: BrandDeal, isCreate: Boolean): Map<String, Any> {
        val brand = d.brandName.trim().take(120)
        require(brand.isNotEmpty()) { "Brand name is required." }
        val campaign = d.campaignTitle.trim().ifEmpty { "$brand collaboration" }.take(160)
        val stage = if (d.stage in BusinessOptions.dealStages) d.stage else "Inquiry"
        val currency = if (d.currencyCode in AppPreferencesRepository.SUPPORTED_CURRENCIES) d.currencyCode else "INR"
        val due = d.dueDate.trim().takeIf { it.isEmpty() || dateRegex.matches(it) } ?: ""

        val map = mutableMapOf<String, Any>(
            "brandName" to brand,
            "contactName" to d.contactName.trim().take(120),
            "contactEmail" to d.contactEmail.trim().take(160),
            "campaignTitle" to campaign,
            "platform" to d.platform.trim().ifEmpty { "YouTube" }.take(60),
            "deliverables" to d.deliverables.trim().take(1000),
            "stage" to stage,
            "currencyCode" to currency,
            "dealAmount" to d.dealAmount.coerceIn(0.0, 1_000_000_000.0),
            "amountReceived" to d.amountReceived.coerceIn(0.0, 1_000_000_000.0),
            "dueDate" to due,
            "notes" to d.notes.trim().take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            map["userId"] = uid
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}
