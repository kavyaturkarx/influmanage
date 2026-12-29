package com.example.feature.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialFullName: String,
    initialPhotoUrl: String?,
    defaultCurrency: String,
    isSaving: Boolean,
    errorMessage: String?,
    onComplete: (CreatorProfile) -> Unit,
    onSignOut: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var step by remember { mutableIntStateOf(0) }

    var fullName by remember { mutableStateOf(initialFullName) }
    var username by remember {
        mutableStateOf(
            initialFullName.lowercase().replace(Regex("[^a-z0-9]"), "").take(20)
        )
    }
    var bio by remember { mutableStateOf("") }
    var pickedLocalPhoto by remember { mutableStateOf<Uri?>(null) }

    var selectedNiche by remember { mutableStateOf(CreatorOptions.niches.first()) }
    var preferredLanguage by remember { mutableStateOf(CreatorOptions.languages.first()) }
    var mainPlatform by remember { mutableStateOf(CreatorOptions.platforms.first()) }
    var otherPlatforms by remember { mutableStateOf(setOf<String>()) }

    var followerRange by remember { mutableStateOf(CreatorOptions.followerRanges.first()) }
    var experienceLevel by remember { mutableStateOf(CreatorOptions.experienceLevels.first()) }
    var primaryObjective by remember { mutableStateOf(CreatorOptions.objectives.first()) }
    var monthlyGoalText by remember { mutableStateOf("12") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedLocalPhoto = uri
        }
    }

    BackHandler(enabled = step > 0) {
        validationError = null
        step -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STEP ${step + 1} OF 3",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.champagneGold
                )
                Text(
                    text = "Sign out",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onSignOut)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                color = ext.champagneGold,
                trackColor = ext.secondarySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = "Creator identity",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set up how your profile appears across your workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        InflumanageCard(contentPadding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    shape = CircleShape,
                                    color = ext.secondarySurface,
                                    border = BorderStroke(1.dp, ext.border)
                                ) {
                                    when {
                                        pickedLocalPhoto != null -> AsyncImage(
                                            model = pickedLocalPhoto,
                                            contentDescription = "Selected profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        !initialPhotoUrl.isNullOrBlank() -> AsyncImage(
                                            model = initialPhotoUrl,
                                            contentDescription = "Account profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        else -> Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = null,
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    InflumanageSecondaryButton(
                                        text = "Choose photo",
                                        leadingIcon = Icons.Outlined.AddAPhoto,
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (pickedLocalPhoto != null) {
                                            "Local preview selected. Cloud photo upload requires Firebase Storage setup."
                                        } else {
                                            "Uses your Google photo by default."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        InflumanageTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(100); validationError = null },
                            label = "Full name",
                            placeholder = "e.g. Aarav Mehta",
                            testTag = "onboarding_fullname_input"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        InflumanageTextField(
                            value = username,
                            onValueChange = {
                                username = it.removePrefix("@").lowercase().replace(" ", "").take(40)
                                validationError = null
                            },
                            label = "Creator username",
                            placeholder = "aaravcreates",
                            supportingText = "Shown as @${username.ifBlank { "handle" }}",
                            testTag = "onboarding_username_input"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        InflumanageTextField(
                            value = bio,
                            onValueChange = { bio = it.take(400) },
                            label = "Short description",
                            placeholder = "What do you create and who is it for?",
                            singleLine = false,
                            minLines = 3,
                            supportingText = "${bio.length}/400",
                            testTag = "onboarding_bio_input"
                        )
                    }

                    1 -> {
                        Text(
                            text = "Niche & platforms",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tell us where and how you publish so we can tailor your workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Primary niche",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.niches.forEach { niche ->
                                InflumanageFilterChip(
                                    label = niche,
                                    selected = selectedNiche == niche,
                                    onClick = { selectedNiche = niche }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Preferred language",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.languages.forEach { lang ->
                                InflumanageFilterChip(
                                    label = lang,
                                    selected = preferredLanguage == lang,
                                    onClick = { preferredLanguage = lang }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Main platform",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.platforms.forEach { platform ->
                                InflumanageFilterChip(
                                    label = platform,
                                    selected = mainPlatform == platform,
                                    onClick = {
                                        mainPlatform = platform
                                        otherPlatforms = otherPlatforms - platform
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Other active platforms (optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.platforms
                                .filter { it != mainPlatform }
                                .forEach { platform ->
                                    val selected = platform in otherPlatforms
                                    InflumanageFilterChip(
                                        label = platform,
                                        selected = selected,
                                        onClick = {
                                            otherPlatforms = if (selected) {
                                                otherPlatforms - platform
                                            } else {
                                                otherPlatforms + platform
                                            }
                                        }
                                    )
                                }
                        }
                    }

                    else -> {
                        Text(
                            text = "Stage & monthly goals",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You can update these targets anytime from your Home dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Current audience range",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.followerRanges.forEach { range ->
                                InflumanageFilterChip(
                                    label = range,
                                    selected = followerRange == range,
                                    onClick = { followerRange = range }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Experience level",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.experienceLevels.forEach { level ->
                                InflumanageFilterChip(
                                    label = level,
                                    selected = experienceLevel == level,
                                    onClick = { experienceLevel = level }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Primary objective",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.objectives.forEach { objective ->
                                InflumanageFilterChip(
                                    label = objective,
                                    selected = primaryObjective == objective,
                                    onClick = { primaryObjective = objective }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        InflumanageTextField(
                            value = monthlyGoalText,
                            onValueChange = { input ->
                                monthlyGoalText = input.filter { it.isDigit() }.take(3)
                                validationError = null
                            },
                            label = "Monthly content goal (pieces per month)",
                            placeholder = "12",
                            supportingText = "Enter a target between 1 and 300.",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            testTag = "onboarding_monthly_goal_input"
                        )
                    }
                }

                val activeError = validationError ?: errorMessage
                if (activeError != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = activeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.error
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    InflumanageSecondaryButton(
                        text = "Back",
                        enabled = !isSaving,
                        onClick = {
                            validationError = null
                            step -= 1
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                InflumanagePrimaryButton(
                    text = if (step < 2) "Continue" else "Complete setup",
                    isLoading = isSaving,
                    testTag = "onboarding_next_button",
                    onClick = {
                        when (step) {
                            0 -> {
                                when {
                                    fullName.trim().isEmpty() -> validationError = "Please enter your full name."
                                    username.trim().length < 2 -> validationError = "Username must be at least 2 characters."
                                    else -> {
                                        validationError = null
                                        step = 1
                                    }
                                }
                            }
                            1 -> {
                                validationError = null
                                step = 2
                            }
                            else -> {
                                val goal = monthlyGoalText.toLongOrNull()
                                if (goal == null || goal !in 1..300) {
                                    validationError = "Enter a monthly content goal between 1 and 300."
                                } else {
                                    validationError = null
                                    onComplete(
                                        CreatorProfile(
                                            fullName = fullName.trim(),
                                            username = username.trim(),
                                            bio = bio.trim(),
                                            photoUrl = initialPhotoUrl,
                                            niche = selectedNiche,
                                            preferredLanguage = preferredLanguage,
                                            mainPlatform = mainPlatform,
                                            otherPlatforms = otherPlatforms.toList(),
                                            followerRange = followerRange,
                                            experienceLevel = experienceLevel,
                                            primaryObjective = primaryObjective,
                                            monthlyContentGoal = goal,
                                            monthlyFollowerGoal = 500L,
                                            currencyCode = defaultCurrency,
                                            onboardingCompleted = true
                                        )
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(if (step > 0) 1.5f else 1f)
                )
            }
        }
    }
}
