package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val niche: String = "Technology",
    val preferredLanguage: String = "English",
    val mainPlatform: String = "YouTube",
    val otherPlatforms: List<String> = emptyList(),
    val followerRange: String = "Starting (0 - 1K)",
    val experienceLevel: String = "Beginner",
    val primaryObjective: String = "Grow Audience",
    val monthlyContentGoal: Long = 12L,
    val monthlyFollowerGoal: Long = 500L,
    val currencyCode: String = "INR",
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CreatorOptions {
    val niches = listOf(
        "Technology", "Education", "Gaming", "Finance", "Lifestyle",
        "Fashion", "Beauty", "Fitness", "Travel", "Entertainment",
        "Business", "Motivation", "Food", "Other"
    )

    val platforms = listOf(
        "YouTube", "Instagram", "Facebook", "TikTok", "LinkedIn", "Podcast", "Blog"
    )

    val languages = listOf(
        "English", "Hindi", "Hinglish", "Spanish", "French", "German", "Other"
    )

    val followerRanges = listOf(
        "Starting (0 - 1K)",
        "Emerging (1K - 10K)",
        "Growing (10K - 50K)",
        "Established (50K - 250K)",
        "Major (250K - 1M)",
        "Top Creator (1M+)"
    )

    val experienceLevels = listOf(
        "Beginner",
        "Intermediate",
        "Full-Time Creator",
        "Studio / Agency"
    )

    val objectives = listOf(
        "Grow Audience",
        "Consistent Publishing",
        "Land Brand Deals",
        "Build Monetisation",
        "Improve Script Quality",
        "Launch Digital Product"
    )

    val currencies = listOf(
        "INR" to "INR (₹)",
        "USD" to "USD ($)",
        "EUR" to "EUR (€)",
        "GBP" to "GBP (£)"
    )
}
