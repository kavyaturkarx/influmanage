package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.GrowthSnapshot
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

class GrowthRepository(private val db: FirebaseFirestore) : GrowthDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Growth Tracker.")

    override fun observeSnapshots(userId: String): Flow<List<GrowthSnapshot>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/growthSnapshots"
        emitAll(
            db.collection("users").document(userId).collection("growthSnapshots")
                .orderBy("snapshotDate", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GrowthSnapshot::class.java,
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

    override suspend fun saveSnapshot(snapshot: GrowthSnapshot): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/growthSnapshots"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("growthSnapshots").document()
            docPath = docRef.path
            docRef.set(normalizePayload(uid, snapshot, isCreate = true)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateSnapshot(snapshotId: String, snapshot: GrowthSnapshot): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/growthSnapshots/$snapshotId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("growthSnapshots").document(snapshotId)
            docPath = docRef.path
            docRef.update(normalizePayload(uid, snapshot, isCreate = false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSnapshot(snapshotId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/growthSnapshots/$snapshotId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("growthSnapshots").document(snapshotId)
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

    private fun normalizePayload(uid: String, s: GrowthSnapshot, isCreate: Boolean): Map<String, Any> {
        val date = s.snapshotDate.trim().takeIf { dateRegex.matches(it) } ?: PlannerDateUtils.todayIso()
        val map = mutableMapOf<String, Any>(
            "platform" to s.platform.trim().ifEmpty { "YouTube" }.take(60),
            "snapshotDate" to date,
            "followers" to s.followers.coerceIn(0L, 1_000_000_000L),
            "views" to s.views.coerceIn(0L, 100_000_000_000L),
            "engagementRate" to s.engagementRate.coerceIn(0.0, 100.0),
            "postsCount" to s.postsCount.coerceIn(0L, 100_000L),
            "notes" to s.notes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            map["userId"] = uid
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}
