package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.CreatorScript
import com.example.data.models.StudioOptions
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

class ScriptRepository(private val db: FirebaseFirestore) : ScriptDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing scripts.")

    override fun observeScripts(userId: String): Flow<List<CreatorScript>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/scripts"
        emitAll(
            db.collection("users").document(userId).collection("scripts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorScript::class.java,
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

    override suspend fun createScript(script: CreatorScript): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scripts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scripts").document()
            docPath = docRef.path
            val payload = normalizeScriptPayload(uid, script, isCreate = true)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateScript(scriptId: String, script: CreatorScript): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scripts/$scriptId"
        return try {
            val uid = requireUserId()
            require(scriptId.isNotBlank()) { "Script ID is required." }
            val docRef = db.collection("users").document(uid).collection("scripts").document(scriptId)
            docPath = docRef.path
            val updates = normalizeScriptPayload(uid, script, isCreate = false)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleFavorite(scriptId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scripts/$scriptId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scripts").document(scriptId)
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

    override suspend fun duplicateScript(script: CreatorScript): Result<String> {
        val copy = script.copy(
            id = "",
            title = "${script.title.trim().take(150)} (Copy)",
            favorite = false,
            revisionCount = 1L,
            lastEditedSummary = "Duplicated from existing script"
        )
        return createScript(copy)
    }

    override suspend fun deleteScript(scriptId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scripts/$scriptId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scripts").document(scriptId)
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

    private fun normalizeScriptPayload(
        uid: String,
        script: CreatorScript,
        isCreate: Boolean
    ): Map<String, Any> {
        val title = script.title.trim().ifEmpty { "Untitled Script" }.take(160)
        val content = script.content.take(30_000)
        val wordCount = StudioOptions.countWords(content)
        val estimatedSeconds = StudioOptions.estimateSpeakingSeconds(wordCount)
        val revisionCount = script.revisionCount.coerceIn(0L, 10_000L)

        val map = buildMap<String, Any?> {
            put("title", title)
            put("topic", script.topic.trim().take(250))
            put("platform", script.platform.trim().ifEmpty { "YouTube" }.take(60))
            put("format", script.format.trim().ifEmpty { "YouTube long-form" }.take(80))
            put("language", script.language.trim().ifEmpty { "English" }.take(50))
            put("duration", script.duration.trim().take(80))
            put("targetAudience", script.targetAudience.trim().take(250))
            put("tone", script.tone.trim().take(60))
            put("storytellingStyle", script.storytellingStyle.trim().take(80))
            put("objective", script.objective.trim().take(120))
            put("folder", script.folder.trim().ifEmpty { "General" }.take(60))
            put("content", content)
            put("wordCount", wordCount)
            put("estimatedSeconds", estimatedSeconds)
            put("favorite", script.favorite)
            put("revisionCount", revisionCount)
            put("lastEditedSummary", script.lastEditedSummary.trim().ifEmpty { "Updated draft" }.take(160))
            put("sourceIdeaId", script.sourceIdeaId?.takeIf { it.isNotBlank() && it.length <= 128 })
            put("updatedAt", FieldValue.serverTimestamp())
            if (isCreate) {
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
            }
        }.filterValues { it != null }

        @Suppress("UNCHECKED_CAST")
        return map as Map<String, Any>
    }
}
