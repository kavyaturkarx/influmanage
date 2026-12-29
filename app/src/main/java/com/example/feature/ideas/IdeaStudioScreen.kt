package com.example.feature.ideas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.IdeaGenerationState
import com.example.ai.GeneratedIdeaPayload
import com.example.ai.IdeaRequest
import com.example.core.common.UiState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSearchBar
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.example.data.models.StudioOptions

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun IdeaStudioScreen(
    profile: CreatorProfile,
    ideasState: UiState<List<ContentIdea>>,
    genState: IdeaGenerationState,
    onGenerateIdea: (IdeaRequest) -> Unit,
    onSaveGeneratedIdea: (GeneratedIdeaPayload, IdeaRequest) -> Unit,
    onUpdateIdea: (String, ContentIdea, () -> Unit) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onTogglePlannerQueue: (ContentIdea) -> Unit,
    onDeleteIdea: (String) -> Unit,
    onConvertToScript: (ContentIdea) -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }

    // Generator form state
    var niche by remember(profile) { mutableStateOf(profile.niche) }
    var platform by remember(profile) { mutableStateOf(profile.mainPlatform) }
    var topic by remember { mutableStateOf("") }
    var targetAudience by remember(profile) { mutableStateOf(profile.followerRange) }
    var language by remember(profile) { mutableStateOf(profile.preferredLanguage) }
    var contentFormat by remember { mutableStateOf(StudioOptions.ideaFormats.first()) }
    var objective by remember(profile) { mutableStateOf(profile.primaryObjective) }
    var tone by remember { mutableStateOf(StudioOptions.tones.first()) }

    // Saved tab filters
    var searchQuery by remember { mutableStateOf("") }
    var filterPlatform by remember { mutableStateOf("All") }
    var filterCategory by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }

    var editingIdea by remember { mutableStateOf<ContentIdea?>(null) }
    var deletingIdea by remember { mutableStateOf<ContentIdea?>(null) }

    val savedIdeas = (ideasState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "AI Idea Studio",
            subtitle = "Structured ideas powered by Gemini",
            onBackClick = onBack
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = ext.champagneGold
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Generate", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("idea_tab_generate")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Saved (${savedIdeas.size})", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("idea_tab_saved")
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InflumanageCard {
                        InflumanageTextField(
                            value = topic,
                            onValueChange = { topic = it.take(200) },
                            label = "Topic or theme",
                            placeholder = "e.g. Budget desk lighting setup for creators",
                            testTag = "idea_topic_input"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InflumanageTextField(
                            value = targetAudience,
                            onValueChange = { targetAudience = it.take(200) },
                            label = "Target audience",
                            placeholder = "e.g. Beginner YouTube educators in India",
                            testTag = "idea_audience_input"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Platform", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.platforms.forEach { item ->
                                InflumanageFilterChip(item, platform == item, onClick = { platform = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Content format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioOptions.ideaFormats.forEach { item ->
                                InflumanageFilterChip(item, contentFormat == item, onClick = { contentFormat = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Niche", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.niches.forEach { item ->
                                InflumanageFilterChip(item, niche == item, onClick = { niche = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Objective", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.objectives.forEach { item ->
                                InflumanageFilterChip(item, objective == item, onClick = { objective = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Tone", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioOptions.tones.forEach { item ->
                                InflumanageFilterChip(item, tone == item, onClick = { tone = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.languages.forEach { item ->
                                InflumanageFilterChip(item, language == item, onClick = { language = item })
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        InflumanagePrimaryButton(
                            text = "Generate idea",
                            leadingIcon = Icons.Outlined.AutoAwesome,
                            isLoading = genState is IdeaGenerationState.Loading,
                            testTag = "generate_idea_button",
                            onClick = {
                                onGenerateIdea(
                                    IdeaRequest(
                                        niche = niche,
                                        platform = platform,
                                        topic = topic.trim(),
                                        targetAudience = targetAudience.trim().ifEmpty { "General creators" },
                                        language = language,
                                        contentFormat = contentFormat,
                                        objective = objective,
                                        tone = tone
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    when (genState) {
                        is IdeaGenerationState.Idle -> Unit
                        is IdeaGenerationState.Loading -> {
                            InflumanageCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = ext.champagneGold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Generating structured idea with Gemini...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        is IdeaGenerationState.Error -> {
                            InflumanageErrorState(
                                message = genState.message,
                                onRetry = {
                                    if (topic.isNotBlank()) {
                                        onGenerateIdea(
                                            IdeaRequest(niche, platform, topic.trim(), targetAudience.trim(), language, contentFormat, objective, tone)
                                        )
                                    }
                                }
                            )
                        }
                        is IdeaGenerationState.Success -> {
                            val idea = genState.idea
                            val req = genState.request
                            GeneratedIdeaCard(
                                payload = idea,
                                platform = req.platform,
                                onSave = {
                                    onSaveGeneratedIdea(idea, req)
                                },
                                onRegenerate = { onGenerateIdea(req) },
                                onConvert = {
                                    val tempIdea = ContentIdea(
                                        title = idea.title,
                                        summary = idea.summary,
                                        targetAudience = idea.targetAudience,
                                        hook = idea.hook,
                                        contentFormat = idea.contentFormat,
                                        platform = req.platform,
                                        category = req.niche,
                                        language = req.language,
                                        tone = req.tone,
                                        objective = req.objective,
                                        valueProposition = idea.valueProposition,
                                        thumbnailConcept = idea.thumbnailConcept,
                                        suggestedDuration = idea.suggestedDuration,
                                        suggestedCta = idea.suggestedCta,
                                        contentStructure = idea.contentStructure
                                    )
                                    onConvertToScript(tempIdea)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            } else {
                when (ideasState) {
                    is UiState.Loading -> InflumanageLoadingState("Loading saved ideas...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) {
                        InflumanageErrorState(message = ideasState.message)
                    }
                    is UiState.Success -> {
                        val filtered = remember(savedIdeas, searchQuery, filterPlatform, filterCategory, favoritesOnly) {
                            savedIdeas.filter { idea ->
                                val matchesQuery = searchQuery.isBlank() ||
                                    idea.title.contains(searchQuery, ignoreCase = true) ||
                                    idea.summary.contains(searchQuery, ignoreCase = true) ||
                                    idea.hook.contains(searchQuery, ignoreCase = true)
                                val matchesPlatform = filterPlatform == "All" || idea.platform.equals(filterPlatform, true)
                                val matchesCategory = filterCategory == "All" || idea.category.equals(filterCategory, true)
                                val matchesFav = !favoritesOnly || idea.favorite
                                matchesQuery && matchesPlatform && matchesCategory && matchesFav
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                InflumanageSearchBar(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = "Search saved ideas...",
                                    testTag = "ideas_search_input"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InflumanageFilterChip("Favorites", favoritesOnly, onClick = { favoritesOnly = !favoritesOnly })
                                    (listOf("All") + CreatorOptions.platforms).forEach { p ->
                                        InflumanageFilterChip(p, filterPlatform == p, onClick = { filterPlatform = p })
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    (listOf("All") + CreatorOptions.niches.take(8)).forEach { c ->
                                        InflumanageFilterChip(c, filterCategory == c, onClick = { filterCategory = c })
                                    }
                                }
                            }

                            if (filtered.isEmpty()) {
                                item {
                                    InflumanageCard {
                                        InflumanageEmptyState(
                                            icon = Icons.Outlined.Lightbulb,
                                            title = if (savedIdeas.isEmpty()) "No saved ideas yet" else "No matching ideas",
                                            message = if (savedIdeas.isEmpty()) {
                                                "Generate a structured idea in the Generate tab and save it here."
                                            } else {
                                                "Try clearing your search or filters."
                                            },
                                            actionLabel = if (savedIdeas.isEmpty()) "Generate an idea" else null,
                                            onActionClick = { selectedTab = 0 }
                                        )
                                    }
                                }
                            } else {
                                items(filtered, key = { it.id }) { idea ->
                                    SavedIdeaCard(
                                        idea = idea,
                                        onToggleFavorite = { onToggleFavorite(idea.id, idea.favorite) },
                                        onEdit = { editingIdea = idea },
                                        onDelete = { deletingIdea = idea },
                                        onConvertToScript = { onConvertToScript(idea) },
                                        onToggleQueue = { onTogglePlannerQueue(idea) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingIdea?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var editTitle by remember(target) { mutableStateOf(target.title) }
        var editSummary by remember(target) { mutableStateOf(target.summary) }
        var editHook by remember(target) { mutableStateOf(target.hook) }
        var editCta by remember(target) { mutableStateOf(target.suggestedCta) }
        var editThumbnail by remember(target) { mutableStateOf(target.thumbnailConcept) }

        ModalBottomSheet(
            onDismissRequest = { editingIdea = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit idea", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                InflumanageTextField(editTitle, { editTitle = it.take(160) }, "Title")
                InflumanageTextField(editHook, { editHook = it.take(600) }, "Opening hook", singleLine = false, minLines = 2)
                InflumanageTextField(editSummary, { editSummary = it.take(1200) }, "Summary", singleLine = false, minLines = 3)
                InflumanageTextField(editThumbnail, { editThumbnail = it.take(600) }, "Thumbnail concept", singleLine = false, minLines = 2)
                InflumanageTextField(editCta, { editCta = it.take(400) }, "Suggested CTA", singleLine = false, minLines = 2)
                InflumanagePrimaryButton(
                    text = "Save changes",
                    onClick = {
                        if (editTitle.trim().isNotEmpty()) {
                            onUpdateIdea(
                                target.id,
                                target.copy(
                                    title = editTitle.trim(),
                                    summary = editSummary.trim(),
                                    hook = editHook.trim(),
                                    thumbnailConcept = editThumbnail.trim(),
                                    suggestedCta = editCta.trim()
                                )
                            ) { editingIdea = null }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    deletingIdea?.let { target ->
        InflumanageConfirmDialog(
            title = "Delete idea?",
            message = "Remove \"${target.title}\" from your saved ideas library?",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                deletingIdea = null
                onDeleteIdea(target.id)
            },
            onDismiss = { deletingIdea = null }
        )
    }
}

@Composable
private fun GeneratedIdeaCard(
    payload: GeneratedIdeaPayload,
    platform: String,
    onSave: () -> Unit,
    onRegenerate: () -> Unit,
    onConvert: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    InflumanageCard(
        backgroundColor = ext.goldTint,
        borderColor = ext.champagneGold.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InflumanageStatusBadge(label = platform, isGold = true)
            if (payload.suggestedDuration.isNotBlank()) {
                InflumanageStatusBadge(label = payload.suggestedDuration)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(payload.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        IdeaField("Opening hook", payload.hook)
        IdeaField("Summary", payload.summary)
        IdeaField("Target audience", payload.targetAudience)
        IdeaField("Format", payload.contentFormat)
        IdeaField("Value proposition", payload.valueProposition)
        IdeaField("Thumbnail concept", payload.thumbnailConcept)
        IdeaField("Suggested CTA", payload.suggestedCta)
        if (payload.contentStructure.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Content structure", style = MaterialTheme.typography.labelMedium, color = ext.champagneGold)
            Spacer(modifier = Modifier.height(4.dp))
            payload.contentStructure.forEachIndexed { idx, beat ->
                Text(
                    text = "${idx + 1}. $beat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InflumanagePrimaryButton(
                text = "Save idea",
                onClick = onSave,
                testTag = "save_generated_idea_button",
                modifier = Modifier.weight(1f)
            )
            InflumanageSecondaryButton(
                text = "Regenerate",
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onRegenerate,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        InflumanageSecondaryButton(
            text = "Convert to script draft",
            leadingIcon = Icons.Outlined.Description,
            onClick = onConvert,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedIdeaCard(
    idea: ContentIdea,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConvertToScript: () -> Unit,
    onToggleQueue: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    InflumanageCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                InflumanageStatusBadge(idea.platform, isGold = true)
                InflumanageStatusBadge(idea.category)
                if (idea.queuedForPlanner) {
                    InflumanageStatusBadge("Queued for Planner", tintColor = ext.success)
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (idea.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorite idea",
                    tint = if (idea.favorite) ext.champagneGold else ext.mutedText
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(idea.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (idea.hook.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Hook: ${idea.hook}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (idea.summary.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(idea.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = ext.border)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit idea", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleQueue) {
                    Icon(
                        imageVector = if (idea.queuedForPlanner) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Queue for content planner",
                        tint = if (idea.queuedForPlanner) ext.champagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete idea", tint = ext.error)
                }
            }
            InflumanageSecondaryButton(
                text = "To script",
                leadingIcon = Icons.Outlined.Description,
                onClick = onConvertToScript
            )
        }
    }
}

@Composable
private fun IdeaField(label: String, value: String) {
    if (value.isBlank()) return
    val ext = InflumanageThemeTokens.colors
    Spacer(modifier = Modifier.height(6.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = ext.champagneGold)
    Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
}
