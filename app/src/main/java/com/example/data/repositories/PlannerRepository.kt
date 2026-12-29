package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.PlannerItem
import com.example.data.models.PlannerOptions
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

class PlannerRepository(private val db: FirebaseFirestore) : PlannerDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Content Planner.")

    override fun observePlannerItems(userId: String): Flow<List<PlannerItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/plannerItems"
        emitAll(
            db.collection("users").document(userId).collection("plannerItems")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlannerItem::class.java,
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

    override suspend fun createItem(item: PlannerItem): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plannerItems"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("plannerItems").document()
            docPath = docRef.path
            docRef.set(normalizePayload(uid, item, isCreate = true)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateItem(itemId: String, item: PlannerItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plannerItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID is required." }
            val docRef = db.collection("users").document(uid).collection("plannerItems").document(itemId)
            docPath = docRef.path
            docRef.update(normalizePayload(uid, item, isCreate = false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateStatus(itemId: String, status: String, disableReminder: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plannerItems/$itemId"
        return try {
            val uid = requireUserId()
            val validStatus = if (status in PlannerOptions.statuses) status else "Idea"
            val docRef = db.collection("users").document(uid).collection("plannerItems").document(itemId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to validStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (disableReminder) {
                updates["reminderEnabled"] = false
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

    override suspend fun deleteItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plannerItems/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("plannerItems").document(itemId)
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

    private fun normalizePayload(uid: String, item: PlannerItem, isCreate: Boolean): Map<String, Any> {
        val title = item.title.trim().take(160)
        require(title.isNotEmpty()) { "Title is required." }
        val normalizedDate = item.scheduledDate.trim().takeIf { it.isEmpty() || dateRegex.matches(it) } ?: ""
        val normalizedTime = item.scheduledTime.trim().takeIf { timeRegex.matches(it) } ?: "10:00"
        val status = if (item.status in PlannerOptions.statuses) item.status else "Idea"
        val priority = if (item.priority in PlannerOptions.priorities) item.priority else "Medium"

        val map = mutableMapOf<String, Any>(
            "title" to title,
            "description" to item.description.trim().take(2000),
            "platform" to item.platform.trim().ifEmpty { "YouTube" }.take(60),
            "format" to item.format.trim().ifEmpty { "YouTube long-form" }.take(80),
            "status" to status,
            "priority" to priority,
            "scheduledDate" to normalizedDate,
            "scheduledTime" to normalizedTime,
            "reminderEnabled" to (item.reminderEnabled && normalizedDate.isNotEmpty()),
            "reminderMinutesBefore" to item.reminderMinutesBefore.coerceIn(0L, 10_080L),
            "checklistNotes" to item.checklistNotes.trim().take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!item.sourceIdeaId.isNullOrBlank()) {
            map["sourceIdeaId"] = item.sourceIdeaId.trim().take(128)
        }
        if (!item.sourceScriptId.isNullOrBlank()) {
            map["sourceScriptId"] = item.sourceScriptId.trim().take(128)
        }
        if (isCreate) {
            map["userId"] = uid
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}
