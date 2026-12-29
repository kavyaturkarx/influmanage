package com.example.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuestWelcomeScreen(
    defaultCurrency: String,
    isSaving: Boolean,
    onStartExploring: (CreatorProfile) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var displayName by remember { mutableStateOf("") }
    var selectedNiche by remember { mutableStateOf("Technology") }
    var selectedLanguage by remember { mutableStateOf("English") }
    var selectedPlatform by remember { mutableStateOf("YouTube") }

    val buildGuestProfile: (Boolean) -> CreatorProfile = { useDefaults ->
        val cleanName = if (useDefaults) "Creator" else displayName.trim().ifEmpty { "Creator" }
        val cleanUsername = cleanName.lowercase()
            .replace(Regex("[^a-z0-9]"), "_")
            .trim('_')
            .take(28)
            .let { if (it.length >= 2) it else "guest_creator" }
        CreatorProfile(
            fullName = cleanName,
            username = cleanUsername,
            bio = "",
            niche = if (useDefaults) "Technology" else selectedNiche,
            preferredLanguage = if (useDefaults) "English" else selectedLanguage,
            mainPlatform = if (useDefaults) "YouTube" else selectedPlatform,
            otherPlatforms = emptyList(),
            followerRange = CreatorOptions.followerRanges.first(),
            experienceLevel = CreatorOptions.experienceLevels.first(),
            primaryObjective = CreatorOptions.objectives.first(),
            monthlyContentGoal = 12L,
            monthlyFollowerGoal = 500L,
            currencyCode = defaultCurrency,
            onboardingCompleted = true
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_influmanage_mark),
                            contentDescription = "INFLUMANAGE logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        InflumanageStatusBadge(label = "GUEST WORKSPACE", isGold = true)
                    }
                    TextButton(
                        onClick = { onStartExploring(buildGuestProfile(true)) },
                        enabled = !isSaving
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Welcome to INFLUMANAGE",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your creator workspace is ready.",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.champagneGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Explore tools to create content, manage collaborations, organise your schedule and track your creator business.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))
                InflumanageCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Optional setup",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Personalise your local workspace or skip right into exploring. No account needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    InflumanageTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Display name (optional)",
                        placeholder = "e.g. Alex Rivera",
                        testTag = "guest_display_name_input"
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Creator niche (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorOptions.niches.take(8).forEach { niche ->
                            InflumanageFilterChip(
                                label = niche,
                                selected = selectedNiche == niche,
                                onClick = { selectedNiche = niche }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Preferred language (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorOptions.languages.forEach { lang ->
                            InflumanageFilterChip(
                                label = lang,
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Main content platform (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorOptions.platforms.forEach { platform ->
                            InflumanageFilterChip(
                                label = platform,
                                selected = selectedPlatform == platform,
                                onClick = { selectedPlatform = platform }
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)) {
                InflumanagePrimaryButton(
                    text = "Start Exploring",
                    isLoading = isSaving,
                    onClick = { onStartExploring(buildGuestProfile(false)) },
                    testTag = "guest_start_exploring_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
