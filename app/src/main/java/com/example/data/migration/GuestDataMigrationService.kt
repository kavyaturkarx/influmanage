package com.example.data.migration

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.common.AppPreferencesRepository
import com.example.data.local.GuestBrandDealEntity
import com.example.data.local.GuestConversationEntity
import com.example.data.local.GuestFinanceEntryEntity
import com.example.data.local.GuestGrowthSnapshotEntity
import com.example.data.local.GuestIdeaEntity
import com.example.data.local.GuestJsonCodec
import com.example.data.local.GuestPlannerItemEntity
import com.example.data.local.GuestProfileEntity
import com.example.data.local.GuestScriptEntity
import com.example.data.local.GuestTaskEntity
import com.example.data.local.InflumanageDatabase
import com.example.data.models.BusinessOptions
import com.example.data.models.CreatorOptions
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerOptions
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "GuestMigration"
private const val MAX_BATCH_OPS = 400
private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
private val HH_MM_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
private val VALID_CURRENCIES = setOf("INR", "USD", "EUR", "GBP")

sealed interface MigrationResult {
    data class Success(val migratedItemsCount: Int, val migratedProfile: Boolean) : MigrationResult
    data class NothingToMigrate(val message: String = "No local guest data to migrate.") : MigrationResult
    data class Failure(val message: String, val cause: Throwable? = null) : MigrationResult
}

object MigrationDeduplicator {
    /**
     * Pure helper used by GuestDataMigrationService and unit tests to guarantee
     * idempotent retries without duplicating already-uploaded records.
     */
    fun <T> filterMissing(
        localItems: List<T>,
        existingRemoteIds: Set<String>,
        idSelector: (T) -> String
    ): List<T> = localItems.filter { item -> idSelector(item) !in existingRemoteIds }

    fun isSafeFirestoreId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && VALID_ID_REGEX.matches(id)
}

class GuestDataMigrationService(
    private val localDb: InflumanageDatabase,
    private val firestore: FirebaseFirestore,
    private val preferencesRepository: AppPreferencesRepository
) {
    constructor(context: Context, preferencesRepository: AppPreferencesRepository) : this(
        localDb = InflumanageDatabase.getInstance(context.applicationContext),
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        preferencesRepository = preferencesRepository
    )

    suspend fun hasPendingGuestData(): Boolean = localDb.hasAnyGuestData()

    suspend fun migrateGuestDataToAccount(authenticatedUid: String): MigrationResult {
        if (authenticatedUid.isBlank()) {
            return MigrationResult.Failure("You must be signed in before migrating guest data.")
        }

        return try {
            val guestProfile = localDb.guestProfileDao().getProfileOnce()
            val ideas = localDb.guestIdeaDao().getAllOnce()
            val scripts = localDb.guestScriptDao().getAllOnce()
            val conversations = localDb.guestConversationDao().getAllOnce()
            val plannerItems = localDb.guestPlannerItemDao().getAllOnce()
            val tasks = localDb.guestTaskDao().getAllOnce()
            val growthSnapshots = localDb.guestGrowthSnapshotDao().getAllOnce()
            val brandDeals = localDb.guestBrandDealDao().getAllOnce()
            val financeEntries = localDb.guestFinanceEntryDao().getAllOnce()

            val totalRecords = ideas.size + scripts.size + conversations.size +
                plannerItems.size + tasks.size + growthSnapshots.size +
                brandDeals.size + financeEntries.size

            if (guestProfile == null && totalRecords == 0) {
                preferencesRepository.resetGuestPreferencesAfterClearOrMigration()
                return MigrationResult.NothingToMigrate()
            }

            val userDoc = firestore.collection("users").document(authenticatedUid)
            var migratedProfile = false

            // 1. Migrate creator profile ONLY if remote account doesn't already have one.
            val remoteProfileSnap = userDoc.get(Source.SERVER).await()
            if (!remoteProfileSnap.exists() && guestProfile != null) {
                val payload = buildProfilePayload(authenticatedUid, guestProfile)
                userDoc.set(payload).await()
                migratedProfile = true
                // Keep local currency preference aligned with migrated profile.
                preferencesRepository.setCurrencyCode(
                    guestProfile.currencyCode.takeIf { it in VALID_CURRENCIES } ?: "INR"
                )
            }

            // 2. Migrate each subcollection idempotently using deterministic IDs.
            var migratedCount = 0
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "ideas",
                items = ideas,
                idOf = { it.id },
                payloadOf = { buildIdeaPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "scripts",
                items = scripts,
                idOf = { it.id },
                payloadOf = { buildScriptPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "conversations",
                items = conversations,
                idOf = { it.id },
                payloadOf = { buildConversationPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "plannerItems",
                items = plannerItems,
                idOf = { it.id },
                payloadOf = { buildPlannerPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "tasks",
                items = tasks,
                idOf = { it.id },
                payloadOf = { buildTaskPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "growthSnapshots",
                items = growthSnapshots,
                idOf = { it.id },
                payloadOf = { buildGrowthPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "brandDeals",
                items = brandDeals,
                idOf = { it.id },
                payloadOf = { buildBrandDealPayload(authenticatedUid, it) }
            )
            migratedCount += migrateCollection(
                userDoc = userDoc,
                subcollection = "financeEntries",
                items = financeEntries,
                idOf = { it.id },
                payloadOf = { buildFinancePayload(authenticatedUid, it) }
            )

            // 3. Verify all records exist on server BEFORE clearing local Room database.
            if (migratedProfile) {
                val verifyProfile = userDoc.get(Source.SERVER).await()
                check(verifyProfile.exists()) { "Migrated profile could not be verified on server." }
            }
            verifyIdsPresent(userDoc, "ideas", ideas.map { it.id })
            verifyIdsPresent(userDoc, "scripts", scripts.map { it.id })
            verifyIdsPresent(userDoc, "conversations", conversations.map { it.id })
            verifyIdsPresent(userDoc, "plannerItems", plannerItems.map { it.id })
            verifyIdsPresent(userDoc, "tasks", tasks.map { it.id })
            verifyIdsPresent(userDoc, "growthSnapshots", growthSnapshots.map { it.id })
            verifyIdsPresent(userDoc, "brandDeals", brandDeals.map { it.id })
            verifyIdsPresent(userDoc, "financeEntries", financeEntries.map { it.id })

            // 4. Only after full verification passes, clear local guest storage and flags.
            localDb.clearAllGuestData()
            preferencesRepository.resetGuestPreferencesAfterClearOrMigration()

            MigrationResult.Success(
                migratedItemsCount = migratedCount,
                migratedProfile = migratedProfile
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Guest data migration failed; local guest data preserved.", e)
            // Keep local Room database intact for safe retry.
            MigrationResult.Failure(
                message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not complete cloud migration. Your local guest data is safely preserved on this device.",
                cause = e
            )
        }
    }

    private suspend fun <T> migrateCollection(
        userDoc: com.google.firebase.firestore.DocumentReference,
        subcollection: String,
        items: List<T>,
        idOf: (T) -> String,
        payloadOf: (T) -> Map<String, Any>
    ): Int {
        if (items.isEmpty()) return 0
        val colRef = userDoc.collection(subcollection)
        val existingIds = colRef.get(Source.SERVER).await().documents.map { it.id }.toSet()
        val missing = MigrationDeduplicator.filterMissing(items, existingIds, idOf)
            .filter { MigrationDeduplicator.isSafeFirestoreId(idOf(it)) }
        if (missing.isEmpty()) return 0

        missing.chunked(MAX_BATCH_OPS).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { item ->
                batch.set(colRef.document(idOf(item)), payloadOf(item))
            }
            batch.commit().await()
        }
        return missing.size
    }

    private suspend fun verifyIdsPresent(
        userDoc: com.google.firebase.firestore.DocumentReference,
        subcollection: String,
        expectedIds: List<String>
    ) {
        val safeIds = expectedIds.filter { MigrationDeduplicator.isSafeFirestoreId(it) }.toSet()
        if (safeIds.isEmpty()) return
        val remoteIds = userDoc.collection(subcollection).get(Source.SERVER).await()
            .documents.map { it.id }.toSet()
        val missing = safeIds - remoteIds
        if (missing.isNotEmpty()) {
            throw IllegalStateException("Verification failed for $subcollection (${missing.size} record(s) missing).")
        }
    }

    private fun buildProfilePayload(uid: String, p: GuestProfileEntity): Map<String, Any> {
        val mainPlatform = p.mainPlatform.trim().ifEmpty { "YouTube" }.take(50)
        val otherPlatforms = GuestJsonCodec.decodeStringList(p.otherPlatformsJson)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(mainPlatform, ignoreCase = true) }
            .distinct()
            .take(10)
        val rawUsername = p.username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_.]"), "")
            .take(40)
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "fullName" to p.fullName.trim().ifEmpty { "Creator" }.take(100),
            "username" to if (rawUsername.length >= 2) rawUsername else "creator",
            "bio" to p.bio.trim().take(400),
            "niche" to p.niche.trim().ifEmpty { CreatorOptions.niches.first() }.take(60),
            "preferredLanguage" to p.preferredLanguage.trim().ifEmpty { "English" }.take(50),
            "mainPlatform" to mainPlatform,
            "otherPlatforms" to otherPlatforms,
            "followerRange" to p.followerRange.trim().ifEmpty { CreatorOptions.followerRanges.first() }.take(60),
            "experienceLevel" to p.experienceLevel.trim().ifEmpty { CreatorOptions.experienceLevels.first() }.take(60),
            "primaryObjective" to p.primaryObjective.trim().ifEmpty { CreatorOptions.objectives.first() }.take(120),
            "monthlyContentGoal" to p.monthlyContentGoal.coerceIn(1L, 300L),
            "monthlyFollowerGoal" to p.monthlyFollowerGoal.coerceIn(0L, 100_000_000L),
            "currencyCode" to if (p.currencyCode in VALID_CURRENCIES) p.currencyCode else "INR",
            "onboardingCompleted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        p.photoUrl?.takeIf { it.isNotBlank() && it.length <= 1000 }?.let { map["photoUrl"] = it }
        return map
    }

    private fun buildIdeaPayload(uid: String, i: GuestIdeaEntity): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to i.title.trim().ifEmpty { "Saved Idea" }.take(160),
        "summary" to i.summary.trim().take(1200),
        "targetAudience" to i.targetAudience.trim().take(300),
        "hook" to i.hook.trim().take(600),
        "contentFormat" to i.contentFormat.trim().ifEmpty { "YouTube long-form" }.take(80),
        "platform" to i.platform.trim().ifEmpty { "YouTube" }.take(60),
        "category" to i.category.trim().ifEmpty { "Other" }.take(60),
        "language" to i.language.trim().ifEmpty { "English" }.take(50),
        "tone" to i.tone.trim().take(60),
        "objective" to i.objective.trim().take(120),
        "valueProposition" to i.valueProposition.trim().take(800),
        "thumbnailConcept" to i.thumbnailConcept.trim().take(600),
        "suggestedDuration" to i.suggestedDuration.trim().take(80),
        "suggestedCta" to i.suggestedCta.trim().take(400),
        "contentStructure" to GuestJsonCodec.decodeStringList(i.contentStructureJson).take(15),
        "favorite" to i.favorite,
        "queuedForPlanner" to i.queuedForPlanner,
        "plannerNote" to i.plannerNote.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildScriptPayload(uid: String, s: GuestScriptEntity): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to s.title.trim().ifEmpty { "Untitled Script" }.take(160),
            "topic" to s.topic.trim().take(250),
            "platform" to s.platform.trim().ifEmpty { "YouTube" }.take(60),
            "format" to s.format.trim().ifEmpty { "YouTube long-form" }.take(80),
            "language" to s.language.trim().ifEmpty { "English" }.take(50),
            "duration" to s.duration.trim().take(80),
            "targetAudience" to s.targetAudience.trim().take(250),
            "tone" to s.tone.trim().take(60),
            "storytellingStyle" to s.storytellingStyle.trim().take(80),
            "objective" to s.objective.trim().take(120),
            "folder" to s.folder.trim().ifEmpty { "General" }.take(60),
            "content" to s.content.take(30_000),
            "wordCount" to s.wordCount.coerceIn(0L, 20_000L),
            "estimatedSeconds" to s.estimatedSeconds.coerceIn(0L, 36_000L),
            "favorite" to s.favorite,
            "revisionCount" to s.revisionCount.coerceIn(0L, 10_000L),
            "lastEditedSummary" to s.lastEditedSummary.trim().ifEmpty { "Migrated from guest workspace" }.take(160),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        s.sourceIdeaId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let { map["sourceIdeaId"] = it }
        return map
    }

    private fun buildConversationPayload(uid: String, c: GuestConversationEntity): Map<String, Any> = mapOf(
        "userId" to uid,
        "role" to if (c.role == "model") "model" else "user",
        "text" to c.text.trim().ifEmpty { " " }.take(16_000),
        "saved" to c.saved,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildPlannerPayload(uid: String, p: GuestPlannerItemEntity): Map<String, Any> {
        val normalizedDate = p.scheduledDate.trim().takeIf { it.isEmpty() || ISO_DATE_REGEX.matches(it) } ?: ""
        val normalizedTime = p.scheduledTime.trim().takeIf { HH_MM_REGEX.matches(it) } ?: "10:00"
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to p.title.trim().ifEmpty { "Scheduled Item" }.take(160),
            "description" to p.description.trim().take(2000),
            "platform" to p.platform.trim().ifEmpty { "YouTube" }.take(60),
            "format" to p.format.trim().ifEmpty { "YouTube long-form" }.take(80),
            "status" to if (p.status in PlannerOptions.statuses) p.status else "Idea",
            "priority" to if (p.priority in PlannerOptions.priorities) p.priority else "Medium",
            "scheduledDate" to normalizedDate,
            "scheduledTime" to normalizedTime,
            "reminderEnabled" to (p.reminderEnabled && normalizedDate.isNotEmpty()),
            "reminderMinutesBefore" to p.reminderMinutesBefore.coerceIn(0L, 10_080L),
            "checklistNotes" to p.checklistNotes.trim().take(1500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        p.sourceIdeaId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let { map["sourceIdeaId"] = it }
        p.sourceScriptId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let { map["sourceScriptId"] = it }
        return map
    }

    private fun buildTaskPayload(uid: String, t: GuestTaskEntity): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to t.title.trim().ifEmpty { "Task" }.take(180),
            "dueDate" to (t.dueDate.trim().takeIf { it.isEmpty() || ISO_DATE_REGEX.matches(it) } ?: ""),
            "category" to t.category.trim().ifEmpty { "Production" }.take(50),
            "priority" to if (t.priority in PlannerOptions.priorities) t.priority else "Medium",
            "completed" to t.completed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        t.linkedPlannerItemId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let { map["linkedPlannerItemId"] = it }
        return map
    }

    private fun buildGrowthPayload(uid: String, g: GuestGrowthSnapshotEntity): Map<String, Any> = mapOf(
        "userId" to uid,
        "platform" to g.platform.trim().ifEmpty { "YouTube" }.take(60),
        "snapshotDate" to (g.snapshotDate.trim().takeIf { ISO_DATE_REGEX.matches(it) } ?: PlannerDateUtils.todayIso()),
        "followers" to g.followers.coerceIn(0L, 1_000_000_000L),
        "views" to g.views.coerceIn(0L, 100_000_000_000L),
        "engagementRate" to g.engagementRate.coerceIn(0.0, 100.0),
        "postsCount" to g.postsCount.coerceIn(0L, 100_000L),
        "notes" to g.notes.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildBrandDealPayload(uid: String, d: GuestBrandDealEntity): Map<String, Any> {
        val brand = d.brandName.trim().ifEmpty { "Brand Partner" }.take(120)
        return mapOf(
            "userId" to uid,
            "brandName" to brand,
            "contactName" to d.contactName.trim().take(120),
            "contactEmail" to d.contactEmail.trim().take(160),
            "campaignTitle" to d.campaignTitle.trim().ifEmpty { "$brand collaboration" }.take(160),
            "platform" to d.platform.trim().ifEmpty { "YouTube" }.take(60),
            "deliverables" to d.deliverables.trim().take(1000),
            "stage" to if (d.stage in BusinessOptions.dealStages) d.stage else "Inquiry",
            "currencyCode" to if (d.currencyCode in VALID_CURRENCIES) d.currencyCode else "INR",
            "dealAmount" to d.dealAmount.coerceIn(0.0, 1_000_000_000.0),
            "amountReceived" to d.amountReceived.coerceIn(0.0, 1_000_000_000.0),
            "dueDate" to (d.dueDate.trim().takeIf { it.isEmpty() || ISO_DATE_REGEX.matches(it) } ?: ""),
            "notes" to d.notes.trim().take(1500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildFinancePayload(uid: String, f: GuestFinanceEntryEntity): Map<String, Any> {
        val type = if (f.entryType == "Expense") "Expense" else "Income"
        val status = when {
            f.paymentStatus in listOf("Received", "Pending", "Paid") -> f.paymentStatus
            type == "Expense" -> "Paid"
            else -> "Received"
        }
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "entryType" to type,
            "title" to f.title.trim().ifEmpty { type }.take(160),
            "category" to f.category.trim().ifEmpty { "Other" }.take(60),
            "amount" to f.amount.coerceIn(0.0, 1_000_000_000.0),
            "currencyCode" to if (f.currencyCode in VALID_CURRENCIES) f.currencyCode else "INR",
            "entryDate" to (f.entryDate.trim().takeIf { ISO_DATE_REGEX.matches(it) } ?: PlannerDateUtils.todayIso()),
            "paymentStatus" to status,
            "counterparty" to f.counterparty.trim().take(120),
            "notes" to f.notes.trim().take(1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        f.linkedDealId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let { map["linkedDealId"] = it }
        return map
    }
}
