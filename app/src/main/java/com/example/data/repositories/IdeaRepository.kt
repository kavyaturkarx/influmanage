package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.ContentIdea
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

class IdeaRepository(private val db: FirebaseFirestore) : IdeaDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing saved ideas.")

    override fun observeIdeas(userId: String): Flow<List<ContentIdea>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/ideas"
        emitAll(
            db.collection("users").document(userId).collection("ideas")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ContentIdea::class.java,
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

    override suspend fun saveIdea(idea: ContentIdea): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ideas"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ideas").document()
            docPath = docRef.path
            val payload = normalizeIdeaPayload(uid, idea, isCreate = true)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateIdea(ideaId: String, idea: ContentIdea): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ideas/$ideaId"
        return try {
            val uid = requireUserId()
            require(ideaId.isNotBlank()) { "Idea ID is required." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            val updates = normalizeIdeaPayload(uid, idea, isCreate = false)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleFavorite(ideaId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ideas/$ideaId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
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

    override suspend fun setQueuedForPlanner(
        ideaId: String,
        queued: Boolean,
        plannerNote: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ideas/$ideaId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "queuedForPlanner" to queued,
                    "plannerNote" to plannerNote.trim().take(300),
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

    override suspend fun deleteIdea(ideaId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ideas/$ideaId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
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

    private fun normalizeIdeaPayload(uid: String, idea: ContentIdea, isCreate: Boolean): Map<String, Any> {
        val title = idea.title.trim().take(160)
        require(title.isNotEmpty()) { "Idea title is required." }

        val map = mutableMapOf<String, Any>(
            "title" to title,
            "summary" to idea.summary.trim().take(1200),
            "targetAudience" to idea.targetAudience.trim().take(300),
            "hook" to idea.hook.trim().take(600),
            "contentFormat" to idea.contentFormat.trim().ifEmpty { "YouTube long-form" }.take(80),
            "platform" to idea.platform.trim().ifEmpty { "YouTube" }.take(60),
            "category" to idea.category.trim().ifEmpty { "Other" }.take(60),
            "language" to idea.language.trim().ifEmpty { "English" }.take(50),
            "tone" to idea.tone.trim().take(60),
            "objective" to idea.objective.trim().take(120),
            "valueProposition" to idea.valueProposition.trim().take(800),
            "thumbnailConcept" to idea.thumbnailConcept.trim().take(600),
            "suggestedDuration" to idea.suggestedDuration.trim().take(80),
            "suggestedCta" to idea.suggestedCta.trim().take(400),
            "contentStructure" to idea.contentStructure.map { it.trim() }.filter { it.isNotEmpty() }.take(15),
            "favorite" to idea.favorite,
            "queuedForPlanner" to idea.queuedForPlanner,
            "plannerNote" to idea.plannerNote.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            map["userId"] = uid
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}
