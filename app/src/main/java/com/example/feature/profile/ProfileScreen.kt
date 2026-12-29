package com.example.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.CreatorProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: CreatorProfile,
    userEmail: String?,
    isGuest: Boolean,
    currencyCode: String,
    ideasCount: Int,
    scriptsCount: Int,
    publishedCount: Int,
    growthSnapshots: List<GrowthSnapshot>,
    brandDeals: List<BrandDeal>,
    financeEntries: List<FinanceEntry>,
    onEditProfile: () -> Unit,
    onCreateAccount: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val context = LocalContext.current
    val latestByPlatform = remember(growthSnapshots) {
        growthSnapshots.groupBy { it.platform }.mapValues { (_, list) ->
            list.maxByOrNull { it.snapshotDate }!!
        }
    }
    val totalLoggedAudience = remember(latestByPlatform) {
        latestByPlatform.values.sumOf { it.followers }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Profile",
            subtitle = "@${profile.username}",
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    InflumanageCard(contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = ext.goldTint,
                                border = BorderStroke(1.dp, ext.champagneGold.copy(alpha = 0.5f))
                            ) {
                                if (!profile.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = profile.photoUrl,
                                        contentDescription = "Creator avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = profile.fullName.take(1).uppercase().ifEmpty { "C" },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = ext.champagneGold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "@${profile.username}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.champagneGold
                                )
                                if (isGuest) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    InflumanageStatusBadge(
                                        label = "Guest Account",
                                        isGold = true
                                    )
                                } else if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        InflumanageSecondaryButton(
                            text = "Edit profile",
                            leadingIcon = Icons.Outlined.Edit,
                            onClick = onEditProfile,
                            testTag = "edit_profile_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isGuest) {
                            Spacer(modifier = Modifier.height(10.dp))
                            InflumanageCard(
                                backgroundColor = ext.goldTint,
                                borderColor = ext.champagneGold.copy(alpha = 0.45f),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    text = "Guest Account",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Your workspace is saved locally on this device. Create a free account anytime to back up and sync across devices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                com.example.core.design.InflumanagePrimaryButton(
                                    text = "Create Your Free Account",
                                    onClick = onCreateAccount,
                                    testTag = "profile_create_account_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InflumanageStatCard(
                            label = "Monthly Goal",
                            value = "${profile.monthlyContentGoal}",
                            subtitle = "content pieces",
                            modifier = Modifier.weight(1f)
                        )
                        InflumanageStatCard(
                            label = "Audience Range",
                            value = profile.experienceLevel,
                            subtitle = profile.followerRange,
                            accentGold = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    InflumanageCard {
                        Text(
                            text = "Creator profile details",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DetailRow("Primary niche", profile.niche)
                        DetailRow("Primary objective", profile.primaryObjective)
                        DetailRow("Preferred language", profile.preferredLanguage)
                        DetailRow("Currency", profile.currencyCode)
                        DetailRow("Main platform", profile.mainPlatform)

                        if (profile.otherPlatforms.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Other active platforms",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                profile.otherPlatforms.forEach { platform ->
                                    InflumanageStatusBadge(label = platform, isGold = false)
                                }
                            }
                        }
                    }
                }

                item {
                    InflumanageCard {
                        Text(
                            text = "Media kit & exports",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Share your creator overview or live business report using Android's Share Sheet — no extra permissions required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InflumanageSecondaryButton(
                            text = "Share media kit summary",
                            leadingIcon = Icons.Outlined.Share,
                            testTag = "share_media_kit_button",
                            onClick = {
                                val text = buildString {
                                    appendLine("CREATOR MEDIA KIT — INFLUMANAGE")
                                    appendLine("────────────────────────────────")
                                    appendLine("${profile.fullName} (@${profile.username})")
                                    if (profile.bio.isNotBlank()) appendLine(profile.bio)
                                    appendLine()
                                    appendLine("Niche: ${profile.niche}")
                                    appendLine("Primary Platform: ${profile.mainPlatform}")
                                    if (profile.otherPlatforms.isNotEmpty()) {
                                        appendLine("Also Active On: ${profile.otherPlatforms.joinToString(", ")}")
                                    }
                                    appendLine("Language: ${profile.preferredLanguage}")
                                    appendLine("Audience Tier: ${profile.followerRange}")
                                    if (latestByPlatform.isNotEmpty()) {
                                        appendLine()
                                        appendLine("Latest Logged Audience (${BusinessOptions.formatCount(totalLoggedAudience)} total):")
                                        latestByPlatform.values.sortedByDescending { it.followers }.forEach { snap ->
                                            appendLine("• ${snap.platform}: ${BusinessOptions.formatCount(snap.followers)} followers • ${String.format("%.1f", snap.engagementRate)}% eng. (${snap.snapshotDate})")
                                        }
                                    }
                                    if (!userEmail.isNullOrBlank()) {
                                        appendLine()
                                        appendLine("Contact: $userEmail")
                                    }
                                }.trim()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Media Kit — ${profile.fullName}")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share media kit"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        InflumanageSecondaryButton(
                            text = "Export business report",
                            leadingIcon = Icons.Outlined.Description,
                            testTag = "export_business_report_button",
                            onClick = {
                                val scopedFin = financeEntries.filter { it.currencyCode == currencyCode }
                                val inc = scopedFin.filter { it.entryType == "Income" && it.paymentStatus == "Received" }.sumOf { it.amount }
                                val exp = scopedFin.filter { it.entryType == "Expense" && it.paymentStatus != "Pending" }.sumOf { it.amount }
                                val pendingInc = scopedFin.filter { it.entryType == "Income" && it.paymentStatus == "Pending" }.sumOf { it.amount }
                                val scopedDeals = brandDeals.filter { it.currencyCode == currencyCode }
                                val report = buildString {
                                    appendLine("INFLUMANAGE BUSINESS REPORT ($currencyCode)")
                                    appendLine("────────────────────────────────")
                                    appendLine("Creator: ${profile.fullName} (@${profile.username})")
                                    appendLine("Primary Goal: ${profile.primaryObjective} (${profile.monthlyContentGoal}/month)")
                                    appendLine()
                                    appendLine("Content Workspace")
                                    appendLine("• Saved Ideas: $ideasCount")
                                    appendLine("• Scripts: $scriptsCount")
                                    appendLine("• Published Content: $publishedCount")
                                    appendLine()
                                    appendLine("Brand Deals ($currencyCode)")
                                    appendLine("• Total Deals: ${brandDeals.size} (${brandDeals.count { it.stage != "Paid" }} active)")
                                    appendLine("• Pipeline Value: ${BusinessOptions.formatMoney(scopedDeals.sumOf { it.dealAmount }, currencyCode)}")
                                    appendLine("• Received: ${BusinessOptions.formatMoney(scopedDeals.sumOf { it.amountReceived }, currencyCode)}")
                                    appendLine("• Balance Due: ${BusinessOptions.formatMoney(scopedDeals.sumOf { it.pendingAmount }, currencyCode)}")
                                    appendLine()
                                    appendLine("Creator Finance ($currencyCode)")
                                    appendLine("• Income Received: ${BusinessOptions.formatMoney(inc, currencyCode)}")
                                    appendLine("• Expenses Paid: ${BusinessOptions.formatMoney(exp, currencyCode)}")
                                    appendLine("• Net Profit: ${BusinessOptions.formatMoney(inc - exp, currencyCode)}")
                                    appendLine("• Pending Receivables: ${BusinessOptions.formatMoney(pendingInc, currencyCode)}")
                                }.trim()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "INFLUMANAGE Report — ${profile.fullName}")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export business report"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    InflumanageCard(
                        onClick = onOpenSettings,
                        testTag = "profile_settings_card"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Settings & preferences",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Theme, currency, notifications, plans & account",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                tint = ext.champagneGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val ext = InflumanageThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
