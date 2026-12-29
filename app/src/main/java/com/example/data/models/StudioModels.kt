package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.ceil

@Keep
@IgnoreExtraProperties
data class ContentIdea(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val targetAudience: String = "",
    val hook: String = "",
    val contentFormat: String = "YouTube long-form",
    val platform: String = "YouTube",
    val category: String = "Technology",
    val language: String = "English",
    val tone: String = "Engaging & clear",
    val objective: String = "Grow Audience",
    val valueProposition: String = "",
    val thumbnailConcept: String = "",
    val suggestedDuration: String = "",
    val suggestedCta: String = "",
    val contentStructure: List<String> = emptyList(),
    val favorite: Boolean = false,
    val queuedForPlanner: Boolean = false,
    val plannerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorScript(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topic: String = "",
    val platform: String = "YouTube",
    val format: String = "YouTube long-form",
    val language: String = "English",
    val duration: String = "8 minutes",
    val targetAudience: String = "",
    val tone: String = "Engaging & clear",
    val storytellingStyle: String = "Problem to solution",
    val objective: String = "Grow Audience",
    val folder: String = "General",
    val content: String = "",
    val wordCount: Long = 0L,
    val estimatedSeconds: Long = 0L,
    val favorite: Boolean = false,
    val revisionCount: Long = 1L,
    val lastEditedSummary: String = "Initial draft",
    val sourceIdeaId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrainMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val saved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StudioOptions {
    val ideaFormats = listOf(
        "YouTube long-form",
        "YouTube Shorts",
        "Instagram Reels",
        "Instagram carousel",
        "Educational video",
        "Documentary",
        "Podcast",
        "Tutorial",
        "Storytelling",
        "Brand advertisement"
    )

    val scriptFormats = listOf(
        "YouTube long-form",
        "YouTube Shorts",
        "Instagram Reels",
        "Documentary",
        "Educational video",
        "Explainer video",
        "Podcast",
        "Storytelling",
        "Product promotion",
        "Brand advertisement",
        "Motivational video"
    )

    val tones = listOf(
        "Calm & authoritative",
        "Engaging & clear",
        "Conversational",
        "Story-driven",
        "Bold & direct",
        "Warm & inspiring",
        "Analytical"
    )

    val storytellingStyles = listOf(
        "Problem to solution",
        "Hero's journey",
        "Case study breakdown",
        "Before & after",
        "Curiosity loop",
        "Chronological narrative"
    )

    val durations = listOf(
        "30 seconds",
        "60 seconds",
        "3 minutes",
        "5 - 8 minutes",
        "10 - 15 minutes",
        "20+ minutes"
    )

    val scriptFolders = listOf(
        "General",
        "YouTube",
        "Shorts",
        "Reels",
        "Sponsored",
        "Podcast",
        "Ideas"
    )

    val brainStarterPrompts = listOf(
        "Build a weekly content plan for my niche",
        "Give me 3 strong opening hooks for my next video",
        "How should I pitch my first brand collaboration?",
        "Review my monthly content goal and suggest a cadence"
    )

    fun countWords(text: String): Long {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0L
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }.toLong().coerceAtMost(20_000L)
    }

    /** Estimates spoken duration assuming ~140 words per minute. */
    fun estimateSpeakingSeconds(wordCount: Long): Long {
        if (wordCount <= 0L) return 0L
        return ceil((wordCount.toDouble() / 140.0) * 60.0).toLong().coerceAtMost(36_000L)
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "0s"
        val mins = seconds / 60L
        val rem = seconds % 60L
        return when {
            mins == 0L -> "${rem}s"
            rem == 0L -> "${mins}m"
            else -> "${mins}m ${rem}s"
        }
    }
}
