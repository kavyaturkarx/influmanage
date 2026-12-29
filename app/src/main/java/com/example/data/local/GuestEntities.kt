package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "guest_profile")
data class GuestProfileEntity(
    @PrimaryKey val id: String = GUEST_PROFILE_ID,
    val fullName: String = "Creator",
    val username: String = "guest_creator",
    val bio: String = "",
    val photoUrl: String? = null,
    val niche: String = "Technology",
    val preferredLanguage: String = "English",
    val mainPlatform: String = "YouTube",
    val otherPlatformsJson: String = "[]",
    val followerRange: String = "Starting (0 - 1K)",
    val experienceLevel: String = "Beginner",
    val primaryObjective: String = "Grow Audience",
    val monthlyContentGoal: Long = 12L,
    val monthlyFollowerGoal: Long = 500L,
    val currencyCode: String = "INR",
    val onboardingCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val GUEST_PROFILE_ID = "guest_profile"
    }
}

@Entity(tableName = "guest_ideas")
data class GuestIdeaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val targetAudience: String,
    val hook: String,
    val contentFormat: String,
    val platform: String,
    val category: String,
    val language: String,
    val tone: String,
    val objective: String,
    val valueProposition: String,
    val thumbnailConcept: String,
    val suggestedDuration: String,
    val suggestedCta: String,
    val contentStructureJson: String,
    val favorite: Boolean,
    val queuedForPlanner: Boolean,
    val plannerNote: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_scripts")
data class GuestScriptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val topic: String,
    val platform: String,
    val format: String,
    val language: String,
    val duration: String,
    val targetAudience: String,
    val tone: String,
    val storytellingStyle: String,
    val objective: String,
    val folder: String,
    val content: String,
    val wordCount: Long,
    val estimatedSeconds: Long,
    val favorite: Boolean,
    val revisionCount: Long,
    val lastEditedSummary: String,
    val sourceIdeaId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_conversations")
data class GuestConversationEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val saved: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_planner_items")
data class GuestPlannerItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val platform: String,
    val format: String,
    val status: String,
    val priority: String,
    val scheduledDate: String,
    val scheduledTime: String,
    val reminderEnabled: Boolean,
    val reminderMinutesBefore: Long,
    val sourceIdeaId: String?,
    val sourceScriptId: String?,
    val checklistNotes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_tasks")
data class GuestTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueDate: String,
    val category: String,
    val priority: String,
    val completed: Boolean,
    val linkedPlannerItemId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_growth_snapshots")
data class GuestGrowthSnapshotEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val snapshotDate: String,
    val followers: Long,
    val views: Long,
    val engagementRate: Double,
    val postsCount: Long,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_brand_deals")
data class GuestBrandDealEntity(
    @PrimaryKey val id: String,
    val brandName: String,
    val contactName: String,
    val contactEmail: String,
    val campaignTitle: String,
    val platform: String,
    val deliverables: String,
    val stage: String,
    val currencyCode: String,
    val dealAmount: Double,
    val amountReceived: Double,
    val dueDate: String,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "guest_finance_entries")
data class GuestFinanceEntryEntity(
    @PrimaryKey val id: String,
    val entryType: String,
    val title: String,
    val category: String,
    val amount: Double,
    val currencyCode: String,
    val entryDate: String,
    val paymentStatus: String,
    val counterparty: String,
    val notes: String,
    val linkedDealId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
