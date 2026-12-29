package com.example.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    profile: CreatorProfile,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (CreatorProfile) -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    BackHandler(onBack = onBack)

    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var username by remember(profile) { mutableStateOf(profile.username) }
    var bio by remember(profile) { mutableStateOf(profile.bio) }
    var niche by remember(profile) { mutableStateOf(profile.niche) }
    var language by remember(profile) { mutableStateOf(profile.preferredLanguage) }
    var mainPlatform by remember(profile) { mutableStateOf(profile.mainPlatform) }
    var otherPlatforms by remember(profile) { mutableStateOf(profile.otherPlatforms.toSet()) }
    var followerRange by remember(profile) { mutableStateOf(profile.followerRange) }
    var experienceLevel by remember(profile) { mutableStateOf(profile.experienceLevel) }
    var objective by remember(profile) { mutableStateOf(profile.primaryObjective) }
    var monthlyGoalText by remember(profile) { mutableStateOf(profile.monthlyContentGoal.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Edit profile",
            subtitle = "Synced with Firestore",
            onBackClick = onBack
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InflumanageTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(100); validationError = null },
                    label = "Full name",
                    testTag = "edit_fullname_input"
                )
                InflumanageTextField(
                    value = username,
                    onValueChange = {
                        username = it.removePrefix("@").lowercase().replace(" ", "").take(40)
                        validationError = null
                    },
                    label = "Username",
                    supportingText = "@${username.ifBlank { "handle" }}",
                    testTag = "edit_username_input"
                )
                InflumanageTextField(
                    value = bio,
                    onValueChange = { bio = it.take(400) },
                    label = "Bio",
                    singleLine = false,
                    minLines = 3,
                    supportingText = "${bio.length}/400",
                    testTag = "edit_bio_input"
                )

                Text("Niche", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.niches.forEach { item ->
                        InflumanageFilterChip(item, niche == item, onClick = { niche = item })
                    }
                }

                Text("Preferred language", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.languages.forEach { item ->
                        InflumanageFilterChip(item, language == item, onClick = { language = item })
                    }
                }

                Text("Main platform", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.platforms.forEach { item ->
                        InflumanageFilterChip(
                            label = item,
                            selected = mainPlatform == item,
                            onClick = {
                                mainPlatform = item
                                otherPlatforms = otherPlatforms - item
                            }
                        )
                    }
                }

                Text("Other platforms", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.platforms.filter { it != mainPlatform }.forEach { item ->
                        val selected = item in otherPlatforms
                        InflumanageFilterChip(
                            label = item,
                            selected = selected,
                            onClick = {
                                otherPlatforms = if (selected) otherPlatforms - item else otherPlatforms + item
                            }
                        )
                    }
                }

                Text("Audience range", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.followerRanges.forEach { item ->
                        InflumanageFilterChip(item, followerRange == item, onClick = { followerRange = item })
                    }
                }

                Text("Experience level", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.experienceLevels.forEach { item ->
                        InflumanageFilterChip(item, experienceLevel == item, onClick = { experienceLevel = item })
                    }
                }

                Text("Primary objective", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.objectives.forEach { item ->
                        InflumanageFilterChip(item, objective == item, onClick = { objective = item })
                    }
                }

                InflumanageTextField(
                    value = monthlyGoalText,
                    onValueChange = { monthlyGoalText = it.filter { c -> c.isDigit() }.take(3); validationError = null },
                    label = "Monthly content goal (1 - 300)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "edit_monthly_goal_input"
                )

                val err = validationError ?: errorMessage
                if (err != null) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = ext.error)
                }

                Spacer(modifier = Modifier.height(6.dp))
                InflumanagePrimaryButton(
                    text = "Save changes",
                    isLoading = isSaving,
                    testTag = "save_profile_button",
                    onClick = {
                        val goal = monthlyGoalText.toLongOrNull()
                        when {
                            fullName.trim().isEmpty() -> validationError = "Full name is required."
                            username.trim().length < 2 -> validationError = "Username must be at least 2 characters."
                            goal == null || goal !in 1..300 -> validationError = "Goal must be between 1 and 300."
                            else -> {
                                validationError = null
                                onSave(
                                    profile.copy(
                                        fullName = fullName.trim(),
                                        username = username.trim(),
                                        bio = bio.trim(),
                                        niche = niche,
                                        preferredLanguage = language,
                                        mainPlatform = mainPlatform,
                                        otherPlatforms = otherPlatforms.toList(),
                                        followerRange = followerRange,
                                        experienceLevel = experienceLevel,
                                        primaryObjective = objective,
                                        monthlyContentGoal = goal
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
