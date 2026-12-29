package com.example.data.repositories

import com.example.core.common.AppPreferencesRepository
import com.example.data.local.GuestConversationEntity
import com.example.data.local.GuestProfileEntity
import com.example.data.local.InflumanageDatabase
import com.example.data.local.toDomain
import com.example.data.local.toGuestEntity
import com.example.data.models.BrainMessage
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import com.example.data.models.PlannerOptions
import com.example.data.models.StudioOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val validCurrencies = setOf("INR", "USD", "EUR", "GBP")
private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
private val hhMmRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

private fun newLocalId(): String = UUID.randomUUID().toString()

class GuestCreatorProfileRepository(
    private val db: InflumanageDatabase
) : CreatorProfileDataSource {

    private val dao = db.guestProfileDao()

    override fun observeProfile(userId: String): Flow<CreatorProfile?> =
        dao.observeProfile().map { it?.toDomain() }

    override suspend fun createProfile(profile: CreatorProfile): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val existing = dao.getProfileOnce()
        val normalized = normalizeProfile(profile)
        dao.upsert(
            normalized.copy(onboardingCompleted = true).toGuestEntity(
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
    }

    override suspend fun updateProfile(profile: CreatorProfile): Result<Unit> = createProfile(profile)

    override suspend fun updateGoals(
        monthlyContentGoal: Long,
        monthlyFollowerGoal: Long,
        primaryObjective: String
    ): Result<Unit> = runCatchingSafe {
        require(monthlyContentGoal in 1..300) { "Monthly content goal must be between 1 and 300." }
        require(monthlyFollowerGoal in 0..100_000_000) { "Follower goal must be between 0 and 100,000,000." }
        val objective = primaryObjective.trim().take(120)
        require(objective.isNotEmpty()) { "Primary objective is required." }
        val now = System.currentTimeMillis()
        if (dao.getProfileOnce() == null) {
            dao.upsert(
                GuestProfileEntity(
                    monthlyContentGoal = monthlyContentGoal,
                    monthlyFollowerGoal = monthlyFollowerGoal,
                    primaryObjective = objective,
                    onboardingCompleted = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        } else {
            dao.updateGoals(monthlyContentGoal, monthlyFollowerGoal, objective, now)
        }
    }

    override suspend fun updateCurrency(currencyCode: String): Result<Unit> = runCatchingSafe {
        val valid = if (currencyCode in validCurrencies) currencyCode else "INR"
        val now = System.currentTimeMillis()
        if (dao.getProfileOnce() == null) {
            dao.upsert(
                GuestProfileEntity(
                    currencyCode = valid,
                    onboardingCompleted = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        } else {
            dao.updateCurrency(valid, now)
        }
    }

    override suspend fun deleteProfile(): Result<Unit> = runCatchingSafe {
        db.clearAllGuestData()
    }

    private fun normalizeProfile(profile: CreatorProfile): CreatorProfile {
        val fullName = profile.fullName.trim().ifEmpty { "Creator" }.take(100)
        val rawUsername = profile.username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_.]"), "")
            .take(40)
        val username = if (rawUsername.length >= 2) rawUsername else "guest_creator"
        val mainPlatform = profile.mainPlatform.trim().ifEmpty { "YouTube" }.take(50)
        val otherPlatforms = profile.otherPlatforms
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(mainPlatform, ignoreCase = true) }
            .distinct()
            .take(10)
        return profile.copy(
            fullName = fullName,
            username = username,
            bio = profile.bio.trim().take(400),
            photoUrl = profile.photoUrl?.takeIf { it.isNotBlank() && it.length <= 1000 },
            niche = profile.niche.trim().ifEmpty { CreatorOptions.niches.first() }.take(60),
            preferredLanguage = profile.preferredLanguage.trim().ifEmpty { "English" }.take(50),
            mainPlatform = mainPlatform,
            otherPlatforms = otherPlatforms,
            followerRange = profile.followerRange.trim().ifEmpty { CreatorOptions.followerRanges.first() }.take(60),
            experienceLevel = profile.experienceLevel.trim().ifEmpty { CreatorOptions.experienceLevels.first() }.take(60),
            primaryObjective = profile.primaryObjective.trim().ifEmpty { CreatorOptions.objectives.first() }.take(120),
            monthlyContentGoal = profile.monthlyContentGoal.coerceIn(1L, 300L),
            monthlyFollowerGoal = profile.monthlyFollowerGoal.coerceIn(0L, 100_000_000L),
            currencyCode = if (profile.currencyCode in validCurrencies) profile.currencyCode else "INR"
        )
    }
}

class GuestIdeaRepository(db: InflumanageDatabase) : IdeaDataSource {
    private val dao = db.guestIdeaDao()

    override fun observeIdeas(userId: String): Flow<List<ContentIdea>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveIdea(idea: ContentIdea): Result<String> = runCatchingSafe {
        val title = idea.title.trim().take(160)
        require(title.isNotEmpty()) { "Idea title is required." }
        val id = newLocalId()
        val now = System.currentTimeMillis()
        val normalized = normalizeIdea(idea, title)
        dao.upsert(normalized.toGuestEntity(entityId = id, createdAtMillis = now, updatedAtMillis = now))
        id
    }

    override suspend fun updateIdea(ideaId: String, idea: ContentIdea): Result<Unit> = runCatchingSafe {
        require(ideaId.isNotBlank()) { "Idea ID is required." }
        val title = idea.title.trim().take(160)
        require(title.isNotEmpty()) { "Idea title is required." }
        val existing = dao.getById(ideaId)
        val now = System.currentTimeMillis()
        val normalized = normalizeIdea(idea, title)
        dao.upsert(
            normalized.toGuestEntity(
                entityId = ideaId,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
    }

    override suspend fun toggleFavorite(ideaId: String, favorite: Boolean): Result<Unit> = runCatchingSafe {
        dao.updateFavorite(ideaId, favorite, System.currentTimeMillis())
    }

    override suspend fun setQueuedForPlanner(
        ideaId: String,
        queued: Boolean,
        plannerNote: String
    ): Result<Unit> = runCatchingSafe {
        dao.updateQueued(ideaId, queued, plannerNote.trim().take(300), System.currentTimeMillis())
    }

    override suspend fun deleteIdea(ideaId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(ideaId)
    }

    private fun normalizeIdea(idea: ContentIdea, title: String): ContentIdea = idea.copy(
        title = title,
        summary = idea.summary.trim().take(1200),
        targetAudience = idea.targetAudience.trim().take(300),
        hook = idea.hook.trim().take(600),
        contentFormat = idea.contentFormat.trim().ifEmpty { "YouTube long-form" }.take(80),
        platform = idea.platform.trim().ifEmpty { "YouTube" }.take(60),
        category = idea.category.trim().ifEmpty { "Other" }.take(60),
        language = idea.language.trim().ifEmpty { "English" }.take(50),
        tone = idea.tone.trim().take(60),
        objective = idea.objective.trim().take(120),
        valueProposition = idea.valueProposition.trim().take(800),
        thumbnailConcept = idea.thumbnailConcept.trim().take(600),
        suggestedDuration = idea.suggestedDuration.trim().take(80),
        suggestedCta = idea.suggestedCta.trim().take(400),
        contentStructure = idea.contentStructure.map { it.trim() }.filter { it.isNotEmpty() }.take(15),
        plannerNote = idea.plannerNote.trim().take(300)
    )
}

class GuestScriptRepository(db: InflumanageDatabase) : ScriptDataSource {
    private val dao = db.guestScriptDao()

    override fun observeScripts(userId: String): Flow<List<CreatorScript>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createScript(script: CreatorScript): Result<String> = runCatchingSafe {
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(normalizeScript(script).toGuestEntity(id, now, now))
        id
    }

    override suspend fun updateScript(scriptId: String, script: CreatorScript): Result<Unit> = runCatchingSafe {
        require(scriptId.isNotBlank()) { "Script ID is required." }
        val existing = dao.getById(scriptId)
        val now = System.currentTimeMillis()
        dao.upsert(normalizeScript(script).toGuestEntity(scriptId, existing?.createdAtMillis ?: now, now))
    }

    override suspend fun toggleFavorite(scriptId: String, favorite: Boolean): Result<Unit> = runCatchingSafe {
        dao.updateFavorite(scriptId, favorite, System.currentTimeMillis())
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

    override suspend fun deleteScript(scriptId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(scriptId)
    }

    private fun normalizeScript(script: CreatorScript): CreatorScript {
        val content = script.content.take(30_000)
        val words = StudioOptions.countWords(content)
        val seconds = StudioOptions.estimateSpeakingSeconds(words)
        return script.copy(
            title = script.title.trim().ifEmpty { "Untitled Script" }.take(160),
            topic = script.topic.trim().take(250),
            platform = script.platform.trim().ifEmpty { "YouTube" }.take(60),
            format = script.format.trim().ifEmpty { "YouTube long-form" }.take(80),
            language = script.language.trim().ifEmpty { "English" }.take(50),
            duration = script.duration.trim().take(80),
            targetAudience = script.targetAudience.trim().take(250),
            tone = script.tone.trim().take(60),
            storytellingStyle = script.storytellingStyle.trim().take(80),
            objective = script.objective.trim().take(120),
            folder = script.folder.trim().ifEmpty { "General" }.take(60),
            content = content,
            wordCount = words,
            estimatedSeconds = seconds,
            revisionCount = script.revisionCount.coerceIn(0L, 10_000L),
            lastEditedSummary = script.lastEditedSummary.trim().ifEmpty { "Updated draft" }.take(160),
            sourceIdeaId = script.sourceIdeaId?.takeIf { it.isNotBlank() && it.length <= 128 }
        )
    }
}

class GuestConversationRepository(db: InflumanageDatabase) : ConversationDataSource {
    private val dao = db.guestConversationDao()

    override fun observeMessages(userId: String): Flow<List<BrainMessage>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addMessage(role: String, text: String): Result<String> = runCatchingSafe {
        val trimmed = text.trim().take(16_000)
        require(trimmed.isNotEmpty()) { "Message text cannot be empty." }
        val normalizedRole = if (role == "model") "model" else "user"
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(
            GuestConversationEntity(
                id = id,
                role = normalizedRole,
                text = trimmed,
                saved = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    override suspend fun toggleSaved(messageId: String, saved: Boolean): Result<Unit> = runCatchingSafe {
        dao.updateSaved(messageId, saved, System.currentTimeMillis())
    }

    override suspend fun deleteMessage(messageId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(messageId)
    }

    override suspend fun clearConversation(): Result<Unit> = runCatchingSafe {
        dao.clearAll()
    }
}

class GuestPlannerRepository(db: InflumanageDatabase) : PlannerDataSource {
    private val dao = db.guestPlannerItemDao()

    override fun observePlannerItems(userId: String): Flow<List<PlannerItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createItem(item: PlannerItem): Result<String> = runCatchingSafe {
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(normalizeItem(item).toGuestEntity(id, now, now))
        id
    }

    override suspend fun updateItem(itemId: String, item: PlannerItem): Result<Unit> = runCatchingSafe {
        require(itemId.isNotBlank()) { "Item ID is required." }
        val existing = dao.getById(itemId)
        val now = System.currentTimeMillis()
        dao.upsert(normalizeItem(item).toGuestEntity(itemId, existing?.createdAtMillis ?: now, now))
    }

    override suspend fun updateStatus(itemId: String, status: String, disableReminder: Boolean): Result<Unit> =
        runCatchingSafe {
            val valid = if (status in PlannerOptions.statuses) status else "Idea"
            dao.updateStatus(itemId, valid, disableReminder, System.currentTimeMillis())
        }

    override suspend fun deleteItem(itemId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(itemId)
    }

    private fun normalizeItem(item: PlannerItem): PlannerItem {
        val title = item.title.trim().take(160)
        require(title.isNotEmpty()) { "Title is required." }
        val normalizedDate = item.scheduledDate.trim().takeIf { it.isEmpty() || isoDateRegex.matches(it) } ?: ""
        val normalizedTime = item.scheduledTime.trim().takeIf { hhMmRegex.matches(it) } ?: "10:00"
        return item.copy(
            title = title,
            description = item.description.trim().take(2000),
            platform = item.platform.trim().ifEmpty { "YouTube" }.take(60),
            format = item.format.trim().ifEmpty { "YouTube long-form" }.take(80),
            status = if (item.status in PlannerOptions.statuses) item.status else "Idea",
            priority = if (item.priority in PlannerOptions.priorities) item.priority else "Medium",
            scheduledDate = normalizedDate,
            scheduledTime = normalizedTime,
            reminderEnabled = item.reminderEnabled && normalizedDate.isNotEmpty(),
            reminderMinutesBefore = item.reminderMinutesBefore.coerceIn(0L, 10_080L),
            sourceIdeaId = item.sourceIdeaId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
            sourceScriptId = item.sourceScriptId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
            checklistNotes = item.checklistNotes.trim().take(1500)
        )
    }
}

class GuestTaskRepository(db: InflumanageDatabase) : TaskDataSource {
    private val dao = db.guestTaskDao()

    override fun observeTasks(userId: String): Flow<List<CreatorTask>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createTask(task: CreatorTask): Result<String> = runCatchingSafe {
        val title = task.title.trim().take(180)
        require(title.isNotEmpty()) { "Task title is required." }
        val id = newLocalId()
        val now = System.currentTimeMillis()
        val normalized = task.copy(
            title = title,
            dueDate = task.dueDate.trim().takeIf { it.isEmpty() || isoDateRegex.matches(it) } ?: "",
            category = task.category.trim().ifEmpty { "Production" }.take(50),
            priority = if (task.priority in PlannerOptions.priorities) task.priority else "Medium",
            linkedPlannerItemId = task.linkedPlannerItemId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        )
        dao.upsert(normalized.toGuestEntity(id, now, now))
        id
    }

    override suspend fun toggleCompleted(taskId: String, completed: Boolean): Result<Unit> = runCatchingSafe {
        dao.updateCompleted(taskId, completed, System.currentTimeMillis())
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(taskId)
    }
}

class GuestGrowthRepository(db: InflumanageDatabase) : GrowthDataSource {
    private val dao = db.guestGrowthSnapshotDao()

    override fun observeSnapshots(userId: String): Flow<List<GrowthSnapshot>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveSnapshot(snapshot: GrowthSnapshot): Result<String> = runCatchingSafe {
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(normalizeSnapshot(snapshot).toGuestEntity(id, now, now))
        id
    }

    override suspend fun updateSnapshot(snapshotId: String, snapshot: GrowthSnapshot): Result<Unit> =
        runCatchingSafe {
            val existing = dao.getById(snapshotId)
            val now = System.currentTimeMillis()
            dao.upsert(normalizeSnapshot(snapshot).toGuestEntity(snapshotId, existing?.createdAtMillis ?: now, now))
        }

    override suspend fun deleteSnapshot(snapshotId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(snapshotId)
    }

    private fun normalizeSnapshot(s: GrowthSnapshot): GrowthSnapshot = s.copy(
        platform = s.platform.trim().ifEmpty { "YouTube" }.take(60),
        snapshotDate = s.snapshotDate.trim().takeIf { isoDateRegex.matches(it) } ?: PlannerDateUtils.todayIso(),
        followers = s.followers.coerceIn(0L, 1_000_000_000L),
        views = s.views.coerceIn(0L, 100_000_000_000L),
        engagementRate = s.engagementRate.coerceIn(0.0, 100.0),
        postsCount = s.postsCount.coerceIn(0L, 100_000L),
        notes = s.notes.trim().take(500)
    )
}

class GuestBrandDealRepository(db: InflumanageDatabase) : BrandDealDataSource {
    private val dao = db.guestBrandDealDao()

    override fun observeDeals(userId: String): Flow<List<BrandDeal>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createDeal(deal: BrandDeal): Result<String> = runCatchingSafe {
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(normalizeDeal(deal).toGuestEntity(id, now, now))
        id
    }

    override suspend fun updateDeal(dealId: String, deal: BrandDeal): Result<Unit> = runCatchingSafe {
        val existing = dao.getById(dealId)
        val now = System.currentTimeMillis()
        dao.upsert(normalizeDeal(deal).toGuestEntity(dealId, existing?.createdAtMillis ?: now, now))
    }

    override suspend fun updateStage(dealId: String, stage: String): Result<Unit> = runCatchingSafe {
        val valid = if (stage in BusinessOptions.dealStages) stage else "Inquiry"
        dao.updateStage(dealId, valid, System.currentTimeMillis())
    }

    override suspend fun recordPayment(dealId: String, newTotalReceived: Double, markPaid: Boolean): Result<Unit> =
        runCatchingSafe {
            dao.updatePayment(dealId, newTotalReceived.coerceIn(0.0, 1_000_000_000.0), markPaid, System.currentTimeMillis())
        }

    override suspend fun deleteDeal(dealId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(dealId)
    }

    private fun normalizeDeal(d: BrandDeal): BrandDeal {
        val brand = d.brandName.trim().take(120)
        require(brand.isNotEmpty()) { "Brand name is required." }
        return d.copy(
            brandName = brand,
            contactName = d.contactName.trim().take(120),
            contactEmail = d.contactEmail.trim().take(160),
            campaignTitle = d.campaignTitle.trim().ifEmpty { "$brand collaboration" }.take(160),
            platform = d.platform.trim().ifEmpty { "YouTube" }.take(60),
            deliverables = d.deliverables.trim().take(1000),
            stage = if (d.stage in BusinessOptions.dealStages) d.stage else "Inquiry",
            currencyCode = if (d.currencyCode in AppPreferencesRepository.SUPPORTED_CURRENCIES) d.currencyCode else "INR",
            dealAmount = d.dealAmount.coerceIn(0.0, 1_000_000_000.0),
            amountReceived = d.amountReceived.coerceIn(0.0, 1_000_000_000.0),
            dueDate = d.dueDate.trim().takeIf { it.isEmpty() || isoDateRegex.matches(it) } ?: "",
            notes = d.notes.trim().take(1500)
        )
    }
}

class GuestFinanceRepository(db: InflumanageDatabase) : FinanceDataSource {
    private val dao = db.guestFinanceEntryDao()

    override fun observeEntries(userId: String): Flow<List<FinanceEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createEntry(entry: FinanceEntry): Result<String> = runCatchingSafe {
        val id = newLocalId()
        val now = System.currentTimeMillis()
        dao.upsert(normalizeEntry(entry).toGuestEntity(id, now, now))
        id
    }

    override suspend fun updateEntry(entryId: String, entry: FinanceEntry): Result<Unit> = runCatchingSafe {
        val existing = dao.getById(entryId)
        val now = System.currentTimeMillis()
        dao.upsert(normalizeEntry(entry).toGuestEntity(entryId, existing?.createdAtMillis ?: now, now))
    }

    override suspend fun deleteEntry(entryId: String): Result<Unit> = runCatchingSafe {
        dao.deleteById(entryId)
    }

    private fun normalizeEntry(e: FinanceEntry): FinanceEntry {
        val title = e.title.trim().take(160)
        require(title.isNotEmpty()) { "Entry title is required." }
        val type = if (e.entryType == "Expense") "Expense" else "Income"
        val status = when {
            e.paymentStatus in listOf("Received", "Pending", "Paid") -> e.paymentStatus
            type == "Expense" -> "Paid"
            else -> "Received"
        }
        return e.copy(
            entryType = type,
            title = title,
            category = e.category.trim().ifEmpty { "Other" }.take(60),
            amount = e.amount.coerceIn(0.0, 1_000_000_000.0),
            currencyCode = if (e.currencyCode in AppPreferencesRepository.SUPPORTED_CURRENCIES) e.currencyCode else "INR",
            entryDate = e.entryDate.trim().takeIf { isoDateRegex.matches(it) } ?: PlannerDateUtils.todayIso(),
            paymentStatus = status,
            counterparty = e.counterparty.trim().take(120),
            notes = e.notes.trim().take(1000),
            linkedDealId = e.linkedDealId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        )
    }
}

private suspend inline fun <T> runCatchingSafe(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
