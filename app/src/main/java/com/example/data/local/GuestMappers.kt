package com.example.data.local

import com.example.core.common.GUEST_LOCAL_USER_ID
import com.example.data.models.BrainMessage
import com.example.data.models.BrandDeal
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerItem
import com.google.firebase.Timestamp
import org.json.JSONArray
import java.util.Date

internal object GuestJsonCodec {
    fun encodeStringList(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

private fun Long.toTimestamp(): Timestamp = Timestamp(Date(this))

fun GuestProfileEntity.toDomain(): CreatorProfile = CreatorProfile(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    fullName = fullName,
    username = username,
    bio = bio,
    photoUrl = photoUrl,
    niche = niche,
    preferredLanguage = preferredLanguage,
    mainPlatform = mainPlatform,
    otherPlatforms = GuestJsonCodec.decodeStringList(otherPlatformsJson),
    followerRange = followerRange,
    experienceLevel = experienceLevel,
    primaryObjective = primaryObjective,
    monthlyContentGoal = monthlyContentGoal,
    monthlyFollowerGoal = monthlyFollowerGoal,
    currencyCode = currencyCode,
    onboardingCompleted = onboardingCompleted,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun CreatorProfile.toGuestEntity(
    createdAtMillis: Long = System.currentTimeMillis(),
    updatedAtMillis: Long = System.currentTimeMillis()
): GuestProfileEntity = GuestProfileEntity(
    id = GuestProfileEntity.GUEST_PROFILE_ID,
    fullName = fullName,
    username = username,
    bio = bio,
    photoUrl = photoUrl,
    niche = niche,
    preferredLanguage = preferredLanguage,
    mainPlatform = mainPlatform,
    otherPlatformsJson = GuestJsonCodec.encodeStringList(otherPlatforms),
    followerRange = followerRange,
    experienceLevel = experienceLevel,
    primaryObjective = primaryObjective,
    monthlyContentGoal = monthlyContentGoal,
    monthlyFollowerGoal = monthlyFollowerGoal,
    currencyCode = currencyCode,
    onboardingCompleted = onboardingCompleted,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestIdeaEntity.toDomain(): ContentIdea = ContentIdea(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    title = title,
    summary = summary,
    targetAudience = targetAudience,
    hook = hook,
    contentFormat = contentFormat,
    platform = platform,
    category = category,
    language = language,
    tone = tone,
    objective = objective,
    valueProposition = valueProposition,
    thumbnailConcept = thumbnailConcept,
    suggestedDuration = suggestedDuration,
    suggestedCta = suggestedCta,
    contentStructure = GuestJsonCodec.decodeStringList(contentStructureJson),
    favorite = favorite,
    queuedForPlanner = queuedForPlanner,
    plannerNote = plannerNote,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun ContentIdea.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestIdeaEntity = GuestIdeaEntity(
    id = entityId,
    title = title,
    summary = summary,
    targetAudience = targetAudience,
    hook = hook,
    contentFormat = contentFormat,
    platform = platform,
    category = category,
    language = language,
    tone = tone,
    objective = objective,
    valueProposition = valueProposition,
    thumbnailConcept = thumbnailConcept,
    suggestedDuration = suggestedDuration,
    suggestedCta = suggestedCta,
    contentStructureJson = GuestJsonCodec.encodeStringList(contentStructure),
    favorite = favorite,
    queuedForPlanner = queuedForPlanner,
    plannerNote = plannerNote,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestScriptEntity.toDomain(): CreatorScript = CreatorScript(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    title = title,
    topic = topic,
    platform = platform,
    format = format,
    language = language,
    duration = duration,
    targetAudience = targetAudience,
    tone = tone,
    storytellingStyle = storytellingStyle,
    objective = objective,
    folder = folder,
    content = content,
    wordCount = wordCount,
    estimatedSeconds = estimatedSeconds,
    favorite = favorite,
    revisionCount = revisionCount,
    lastEditedSummary = lastEditedSummary,
    sourceIdeaId = sourceIdeaId,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun CreatorScript.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestScriptEntity = GuestScriptEntity(
    id = entityId,
    title = title,
    topic = topic,
    platform = platform,
    format = format,
    language = language,
    duration = duration,
    targetAudience = targetAudience,
    tone = tone,
    storytellingStyle = storytellingStyle,
    objective = objective,
    folder = folder,
    content = content,
    wordCount = wordCount,
    estimatedSeconds = estimatedSeconds,
    favorite = favorite,
    revisionCount = revisionCount,
    lastEditedSummary = lastEditedSummary,
    sourceIdeaId = sourceIdeaId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestConversationEntity.toDomain(): BrainMessage = BrainMessage(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    role = role,
    text = text,
    saved = saved,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun GuestPlannerItemEntity.toDomain(): PlannerItem = PlannerItem(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    title = title,
    description = description,
    platform = platform,
    format = format,
    status = status,
    priority = priority,
    scheduledDate = scheduledDate,
    scheduledTime = scheduledTime,
    reminderEnabled = reminderEnabled,
    reminderMinutesBefore = reminderMinutesBefore,
    sourceIdeaId = sourceIdeaId,
    sourceScriptId = sourceScriptId,
    checklistNotes = checklistNotes,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun PlannerItem.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestPlannerItemEntity = GuestPlannerItemEntity(
    id = entityId,
    title = title,
    description = description,
    platform = platform,
    format = format,
    status = status,
    priority = priority,
    scheduledDate = scheduledDate,
    scheduledTime = scheduledTime,
    reminderEnabled = reminderEnabled,
    reminderMinutesBefore = reminderMinutesBefore,
    sourceIdeaId = sourceIdeaId,
    sourceScriptId = sourceScriptId,
    checklistNotes = checklistNotes,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestTaskEntity.toDomain(): CreatorTask = CreatorTask(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    title = title,
    dueDate = dueDate,
    category = category,
    priority = priority,
    completed = completed,
    linkedPlannerItemId = linkedPlannerItemId,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun CreatorTask.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestTaskEntity = GuestTaskEntity(
    id = entityId,
    title = title,
    dueDate = dueDate,
    category = category,
    priority = priority,
    completed = completed,
    linkedPlannerItemId = linkedPlannerItemId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestGrowthSnapshotEntity.toDomain(): GrowthSnapshot = GrowthSnapshot(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    platform = platform,
    snapshotDate = snapshotDate,
    followers = followers,
    views = views,
    engagementRate = engagementRate,
    postsCount = postsCount,
    notes = notes,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun GrowthSnapshot.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestGrowthSnapshotEntity = GuestGrowthSnapshotEntity(
    id = entityId,
    platform = platform,
    snapshotDate = snapshotDate,
    followers = followers,
    views = views,
    engagementRate = engagementRate,
    postsCount = postsCount,
    notes = notes,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestBrandDealEntity.toDomain(): BrandDeal = BrandDeal(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    brandName = brandName,
    contactName = contactName,
    contactEmail = contactEmail,
    campaignTitle = campaignTitle,
    platform = platform,
    deliverables = deliverables,
    stage = stage,
    currencyCode = currencyCode,
    dealAmount = dealAmount,
    amountReceived = amountReceived,
    dueDate = dueDate,
    notes = notes,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun BrandDeal.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestBrandDealEntity = GuestBrandDealEntity(
    id = entityId,
    brandName = brandName,
    contactName = contactName,
    contactEmail = contactEmail,
    campaignTitle = campaignTitle,
    platform = platform,
    deliverables = deliverables,
    stage = stage,
    currencyCode = currencyCode,
    dealAmount = dealAmount,
    amountReceived = amountReceived,
    dueDate = dueDate,
    notes = notes,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GuestFinanceEntryEntity.toDomain(): FinanceEntry = FinanceEntry(
    id = id,
    userId = GUEST_LOCAL_USER_ID,
    entryType = entryType,
    title = title,
    category = category,
    amount = amount,
    currencyCode = currencyCode,
    entryDate = entryDate,
    paymentStatus = paymentStatus,
    counterparty = counterparty,
    notes = notes,
    linkedDealId = linkedDealId,
    createdAt = createdAtMillis.toTimestamp(),
    updatedAt = updatedAtMillis.toTimestamp()
)

fun FinanceEntry.toGuestEntity(
    entityId: String,
    createdAtMillis: Long,
    updatedAtMillis: Long
): GuestFinanceEntryEntity = GuestFinanceEntryEntity(
    id = entityId,
    entryType = entryType,
    title = title,
    category = category,
    amount = amount,
    currencyCode = currencyCode,
    entryDate = entryDate,
    paymentStatus = paymentStatus,
    counterparty = counterparty,
    notes = notes,
    linkedDealId = linkedDealId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
