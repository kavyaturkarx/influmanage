package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

class CreatorProfileRepository(private val db: FirebaseFirestore) : CreatorProfileDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing your profile.")

    override fun observeProfile(userId: String): Flow<CreatorProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            CreatorProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createProfile(profile: CreatorProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val sanitized = validateAndNormalize(profile)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("fullName", sanitized.fullName)
                put("username", sanitized.username)
                put("bio", sanitized.bio)
                put("photoUrl", sanitized.photoUrl?.takeIf { it.isNotBlank() && it.length <= 1000 })
                put("niche", sanitized.niche)
                put("preferredLanguage", sanitized.preferredLanguage)
                put("mainPlatform", sanitized.mainPlatform)
                put("otherPlatforms", sanitized.otherPlatforms)
                put("followerRange", sanitized.followerRange)
                put("experienceLevel", sanitized.experienceLevel)
                put("primaryObjective", sanitized.primaryObjective)
                put("monthlyContentGoal", sanitized.monthlyContentGoal)
                put("monthlyFollowerGoal", sanitized.monthlyFollowerGoal)
                put("currencyCode", sanitized.currencyCode)
                put("onboardingCompleted", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(profile: CreatorProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val sanitized = validateAndNormalize(profile)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = buildMap<String, Any?> {
                put("fullName", sanitized.fullName)
                put("username", sanitized.username)
                put("bio", sanitized.bio)
                put("photoUrl", sanitized.photoUrl?.takeIf { it.isNotBlank() && it.length <= 1000 })
                put("niche", sanitized.niche)
                put("preferredLanguage", sanitized.preferredLanguage)
                put("mainPlatform", sanitized.mainPlatform)
                put("otherPlatforms", sanitized.otherPlatforms)
                put("followerRange", sanitized.followerRange)
                put("experienceLevel", sanitized.experienceLevel)
                put("primaryObjective", sanitized.primaryObjective)
                put("monthlyContentGoal", sanitized.monthlyContentGoal)
                put("monthlyFollowerGoal", sanitized.monthlyFollowerGoal)
                put("currencyCode", sanitized.currencyCode)
                put("onboardingCompleted", true)
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateGoals(
        monthlyContentGoal: Long,
        monthlyFollowerGoal: Long,
        primaryObjective: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(monthlyContentGoal in 1..300) { "Monthly content goal must be between 1 and 300." }
            require(monthlyFollowerGoal in 0..100_000_000) { "Follower goal must be between 0 and 100,000,000." }
            val objective = primaryObjective.trim().take(120)
            require(objective.isNotEmpty()) { "Primary objective is required." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "monthlyContentGoal" to monthlyContentGoal,
                    "monthlyFollowerGoal" to monthlyFollowerGoal,
                    "primaryObjective" to objective,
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

    override suspend fun updateCurrency(currencyCode: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val validCurrency = if (currencyCode in validCurrencies) currencyCode else "INR"
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "currencyCode" to validCurrency,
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

    override suspend fun deleteProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            docPath = userDoc.path

            val subcollections = listOf(
                "ideas",
                "scripts",
                "conversations",
                "plannerItems",
                "tasks",
                "growthSnapshots",
                "brandDeals",
                "financeEntries"
            )
            for (sub in subcollections) {
                var snap = userDoc.collection(sub).limit(400).get().await()
                while (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                    snap = userDoc.collection(sub).limit(400).get().await()
                }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateAndNormalize(profile: CreatorProfile): CreatorProfile {
        val fullName = profile.fullName.trim().take(100)
        require(fullName.isNotEmpty()) { "Full name is required." }

        val username = profile.username.trim().removePrefix("@").lowercase().take(40)
        require(username.length >= 2) { "Username must be at least 2 characters." }

        val bio = profile.bio.trim().take(400)
        val niche = profile.niche.trim().ifEmpty { CreatorOptions.niches.first() }.take(60)
        val language = profile.preferredLanguage.trim().ifEmpty { "English" }.take(50)
        val mainPlatform = profile.mainPlatform.trim().ifEmpty { "YouTube" }.take(50)
        val otherPlatforms = profile.otherPlatforms
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(mainPlatform, ignoreCase = true) }
            .distinct()
            .take(10)
        val followerRange = profile.followerRange.trim().ifEmpty { CreatorOptions.followerRanges.first() }.take(60)
        val experience = profile.experienceLevel.trim().ifEmpty { CreatorOptions.experienceLevels.first() }.take(60)
        val objective = profile.primaryObjective.trim().ifEmpty { CreatorOptions.objectives.first() }.take(120)
        val contentGoal = profile.monthlyContentGoal.coerceIn(1L, 300L)
        val followerGoal = profile.monthlyFollowerGoal.coerceIn(0L, 100_000_000L)
        val currency = if (profile.currencyCode in validCurrencies) profile.currencyCode else "INR"

        return profile.copy(
            fullName = fullName,
            username = username,
            bio = bio,
            niche = niche,
            preferredLanguage = language,
            mainPlatform = mainPlatform,
            otherPlatforms = otherPlatforms,
            followerRange = followerRange,
            experienceLevel = experience,
            primaryObjective = objective,
            monthlyContentGoal = contentGoal,
            monthlyFollowerGoal = followerGoal,
            currencyCode = currency
        )
    }

    companion object {
        private val validCurrencies = setOf("INR", "USD", "EUR", "GBP")
    }
}
