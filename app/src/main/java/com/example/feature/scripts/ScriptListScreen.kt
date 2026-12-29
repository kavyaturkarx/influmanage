package com.example.feature.scripts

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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.StreamingTextState
import com.example.ai.ScriptRequest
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
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.StudioOptions

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptListScreen(
    profile: CreatorProfile,
    scriptsState: UiState<List<CreatorScript>>,
    scriptGenState: StreamingTextState,
    onOpenScript: (String) -> Unit,
    onCreateBlankScript: (title: String, platform: String, format: String, folder: String, language: String, onCreated: (String) -> Unit) -> Unit,
    onGenerateScript: (ScriptRequest, title: String, folder: String, onCreated: (String) -> Unit) -> Unit,
    onResetGeneration: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onDuplicate: (CreatorScript) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var deletingScript by remember { mutableStateOf<CreatorScript?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onResetGeneration()
                    showCreateSheet = true
                },
                containerColor = ext.charcoal,
                contentColor = ext.onCharcoal,
                modifier = Modifier.testTag("new_script_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "New script")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            InflumanageTopBar(
                title = "Script Studio",
                subtitle = "Write, refine & organize scripts",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            onResetGeneration()
                            showCreateSheet = true
                        },
                        modifier = Modifier.testTag("new_script_header_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = "Create script with AI", tint = ext.champagneGold)
                    }
                }
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (scriptsState) {
                    is UiState.Loading -> InflumanageLoadingState("Loading your scripts...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) {
                        InflumanageErrorState(message = scriptsState.message)
                    }
                    is UiState.Success -> {
                        val scripts = scriptsState.data
                        val filtered = remember(scripts, searchQuery, selectedFolder, favoritesOnly) {
                            scripts.filter { s ->
                                val matchesQuery = searchQuery.isBlank() ||
                                    s.title.contains(searchQuery, true) ||
                                    s.topic.contains(searchQuery, true) ||
                                    s.content.contains(searchQuery, true)
                                val matchesFolder = selectedFolder == "All" || s.folder.equals(selectedFolder, true)
                                val matchesFav = !favoritesOnly || s.favorite
                                matchesQuery && matchesFolder && matchesFav
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                InflumanageSearchBar(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = "Search scripts...",
                                    testTag = "scripts_search_input"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InflumanageFilterChip("Favorites", favoritesOnly, onClick = { favoritesOnly = !favoritesOnly })
                                    (listOf("All") + StudioOptions.scriptFolders).forEach { folder ->
                                        InflumanageFilterChip(folder, selectedFolder == folder, onClick = { selectedFolder = folder })
                                    }
                                }
                            }

                            if (filtered.isEmpty()) {
                                item {
                                    InflumanageCard {
                                        InflumanageEmptyState(
                                            icon = Icons.Outlined.Description,
                                            title = if (scripts.isEmpty()) "No scripts yet" else "No matching scripts",
                                            message = if (scripts.isEmpty()) {
                                                "Start with a blank draft or generate a full structured script with Gemini."
                                            } else {
                                                "Adjust your folder or search filter."
                                            },
                                            actionLabel = if (scripts.isEmpty()) "Create script" else null,
                                            onActionClick = {
                                                onResetGeneration()
                                                showCreateSheet = true
                                            }
                                        )
                                    }
                                }
                            } else {
                                items(filtered, key = { it.id }) { script ->
                                    InflumanageCard(
                                        onClick = { onOpenScript(script.id) },
                                        testTag = "script_card_${script.id}"
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                InflumanageStatusBadge(script.folder, isGold = true)
                                                InflumanageStatusBadge(script.platform)
                                            }
                                            IconButton(onClick = { onToggleFavorite(script.id, script.favorite) }) {
                                                Icon(
                                                    imageVector = if (script.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                                    contentDescription = "Favorite script",
                                                    tint = if (script.favorite) ext.champagneGold else ext.mutedText
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            script.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${script.wordCount} words • ~${StudioOptions.formatDuration(script.estimatedSeconds)} read • Rev ${script.revisionCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText
                                        )
                                        if (script.content.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = script.content.replace("\n", " ").take(130),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            IconButton(onClick = { onDuplicate(script) }) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate script", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { deletingScript = script }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete script", tint = ext.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var platform by remember(profile) { mutableStateOf(profile.mainPlatform) }
        var format by remember { mutableStateOf(StudioOptions.scriptFormats.first()) }
        var folder by remember { mutableStateOf("General") }
        var language by remember(profile) { mutableStateOf(profile.preferredLanguage) }
        var duration by remember { mutableStateOf("5 - 8 minutes") }
        var audience by remember(profile) { mutableStateOf(profile.followerRange) }
        var tone by remember { mutableStateOf(StudioOptions.tones.first()) }
        var style by remember { mutableStateOf(StudioOptions.storytellingStyles.first()) }
        var objective by remember(profile) { mutableStateOf(profile.primaryObjective) }

        val isGenerating = scriptGenState is StreamingTextState.Loading || scriptGenState is StreamingTextState.Streaming

        ModalBottomSheet(
            onDismissRequest = { if (!isGenerating) showCreateSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New script", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                InflumanageTextField(title, { title = it.take(160) }, "Title (optional for AI)", placeholder = "e.g. Why Most Creators Quit After 90 Days", testTag = "script_new_title_input")
                InflumanageTextField(topic, { topic = it.take(250) }, "Topic (required for AI generation)", placeholder = "What should this script teach, tell, or promote?", testTag = "script_new_topic_input")
                InflumanageTextField(audience, { audience = it.take(250) }, "Target audience")

                Text("Platform", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.platforms.forEach { p -> InflumanageFilterChip(p, platform == p, onClick = { platform = p }) }
                }

                Text("Script format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioOptions.scriptFormats.forEach { f -> InflumanageFilterChip(f, format == f, onClick = { format = f }) }
                }

                Text("Folder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioOptions.scriptFolders.forEach { f -> InflumanageFilterChip(f, folder == f, onClick = { folder = f }) }
                }

                Text("Duration", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioOptions.durations.forEach { d -> InflumanageFilterChip(d, duration == d, onClick = { duration = d }) }
                }

                Text("Tone", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioOptions.tones.forEach { t -> InflumanageFilterChip(t, tone == t, onClick = { tone = t }) }
                }

                Text("Storytelling style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioOptions.storytellingStyles.forEach { s -> InflumanageFilterChip(s, style == s, onClick = { style = s }) }
                }

                Text("Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorOptions.languages.forEach { l -> InflumanageFilterChip(l, language == l, onClick = { language = l }) }
                }

                if (scriptGenState is StreamingTextState.Error) {
                    Text(scriptGenState.message, style = MaterialTheme.typography.bodySmall, color = ext.error)
                }
                if (scriptGenState is StreamingTextState.Loading || scriptGenState is StreamingTextState.Streaming) {
                    InflumanageCard(backgroundColor = ext.goldTint, borderColor = ext.champagneGold.copy(alpha = 0.45f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = ext.champagneGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Writing script with Gemini...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (scriptGenState is StreamingTextState.Streaming) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = scriptGenState.text.takeLast(500),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                InflumanagePrimaryButton(
                    text = "Generate script with AI",
                    leadingIcon = Icons.Outlined.AutoAwesome,
                    isLoading = isGenerating,
                    testTag = "generate_script_submit_button",
                    onClick = {
                        onGenerateScript(
                            ScriptRequest(
                                topic = topic.ifBlank { title },
                                platform = platform,
                                language = language,
                                duration = duration,
                                targetAudience = audience.ifBlank { "General creators" },
                                tone = tone,
                                format = format,
                                storytellingStyle = style,
                                objective = objective
                            ),
                            title.ifBlank { topic },
                            folder
                        ) { newId ->
                            showCreateSheet = false
                            onOpenScript(newId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                InflumanageSecondaryButton(
                    text = "Start blank draft",
                    enabled = !isGenerating,
                    onClick = {
                        onCreateBlankScript(title.ifBlank { topic.ifBlank { "Untitled Script" } }, platform, format, folder, language) { newId ->
                            showCreateSheet = false
                            onOpenScript(newId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }

    deletingScript?.let { target ->
        InflumanageConfirmDialog(
            title = "Delete script?",
            message = "Permanently delete \"${target.title}\"?",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                deletingScript = null
                onDelete(target.id)
            },
            onDismiss = { deletingScript = null }
        )
    }
}
