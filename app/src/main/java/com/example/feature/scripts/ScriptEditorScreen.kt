package com.example.feature.scripts

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.StreamingTextState
import com.example.ai.AiEditAction
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.CreatorScript
import com.example.data.models.StudioOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScriptEditorScreen(
    script: CreatorScript,
    aiEditState: StreamingTextState,
    activeEditAction: AiEditAction?,
    onSaveSuspend: suspend (String, CreatorScript) -> Result<Unit>,
    onToggleFavorite: (String, Boolean) -> Unit,
    onDuplicate: (CreatorScript) -> Unit,
    onDelete: (String, () -> Unit) -> Unit,
    onRunAiEdit: (content: String, action: AiEditAction, platform: String, language: String) -> Unit,
    onDismissAiPreview: () -> Unit,
    onOpenTeleprompter: (String) -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var title by remember(script.id) { mutableStateOf(script.title) }
    var content by remember(script.id) { mutableStateOf(script.content) }
    var folder by remember(script.id) { mutableStateOf(script.folder) }
    var revisionCount by remember(script.id) { mutableLongStateOf(script.revisionCount) }
    var previousContentForUndo by remember(script.id) { mutableStateOf<String?>(null) }
    var saveStatus by remember(script.id) { mutableStateOf("Saved") }
    var isDirty by remember(script.id) { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val wordCount = remember(content) { StudioOptions.countWords(content) }
    val estSeconds = remember(wordCount) { StudioOptions.estimateSpeakingSeconds(wordCount) }

    suspend fun persistNow(summary: String) {
        saveStatus = "Saving..."
        val nextRev = revisionCount + 1L
        val updated = script.copy(
            title = title.trim().ifEmpty { "Untitled Script" },
            content = content,
            folder = folder,
            wordCount = wordCount,
            estimatedSeconds = estSeconds,
            revisionCount = nextRev.coerceAtMost(10_000L),
            lastEditedSummary = summary
        )
        onSaveSuspend(script.id, updated)
            .onSuccess {
                revisionCount = nextRev
                isDirty = false
                saveStatus = "Saved"
            }
            .onFailure {
                saveStatus = "Save failed"
            }
    }

    // Debounced auto-save after 2s of inactivity when dirty
    LaunchedEffect(title, content, folder, isDirty) {
        if (!isDirty) return@LaunchedEffect
        delay(2000L)
        persistNow("Auto-saved")
    }

    BackHandler {
        if (isDirty) {
            scope.launch {
                persistNow("Saved on exit")
                onBack()
            }
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Script Editor",
            subtitle = "$saveStatus • $wordCount words • ~${StudioOptions.formatDuration(estSeconds)}",
            onBackClick = {
                if (isDirty) {
                    scope.launch {
                        persistNow("Saved on exit")
                        onBack()
                    }
                } else {
                    onBack()
                }
            },
            actions = {
                IconButton(
                    onClick = { scope.launch { persistNow("Manual save") } },
                    modifier = Modifier.testTag("script_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = "Save script", tint = ext.champagneGold)
                }
                IconButton(onClick = { onToggleFavorite(script.id, script.favorite) }) {
                    Icon(
                        imageVector = if (script.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite script",
                        tint = if (script.favorite) ext.champagneGold else ext.mutedText
                    )
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // Utility toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previousContentForUndo != null) {
                        IconButton(
                            onClick = {
                                content = previousContentForUndo!!
                                previousContentForUndo = null
                                isDirty = true
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo last change", tint = ext.champagneGold)
                        }
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString("$title\n\n$content"))
                        saveStatus = "Copied"
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy script", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, title)
                            putExtra(Intent.EXTRA_TEXT, "$title\n\n$content")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share script"))
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share script", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDuplicate(script.copy(title = title, content = content, folder = folder)) }) {
                        Icon(Icons.Outlined.FileCopy, contentDescription = "Duplicate script", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = {
                            if (isDirty) {
                                scope.launch {
                                    persistNow("Saved before Teleprompter")
                                    onOpenTeleprompter(script.id)
                                }
                            } else {
                                onOpenTeleprompter(script.id)
                            }
                        },
                        modifier = Modifier.testTag("script_open_teleprompter_button")
                    ) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = "Read in Teleprompter", tint = ext.champagneGold)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete script", tint = ext.error)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    InflumanageStatusBadge(script.platform, isGold = true)
                    Spacer(modifier = Modifier.width(4.dp))
                    InflumanageStatusBadge("Rev $revisionCount")
                }

                // Folder selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioOptions.scriptFolders.forEach { f ->
                        InflumanageFilterChip(f, folder == f, onClick = { folder = f; isDirty = true })
                    }
                }

                // AI Editing Tools strip (all 11 actions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ext.champagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                    AiEditAction.entries.forEach { action ->
                        InflumanageFilterChip(
                            label = action.label,
                            selected = activeEditAction == action,
                            onClick = { onRunAiEdit(content, action, script.platform, script.language) },
                            testTag = "ai_edit_${action.name.lowercase()}"
                        )
                    }
                }

                HorizontalDivider(color = ext.border)

                // Title & Body Editor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(160)
                            isDirty = true
                            saveStatus = "Unsaved"
                        },
                        placeholder = { Text("Script title", color = ext.mutedText) },
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ext.champagneGold,
                            unfocusedBorderColor = ext.border,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("script_editor_title_input")
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = {
                            content = it.take(30_000)
                            isDirty = true
                            saveStatus = "Unsaved"
                        },
                        placeholder = {
                            Text(
                                "Write your script here with ## section headers or run an AI editing tool above...",
                                color = ext.mutedText
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                        minLines = 18,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ext.champagneGold,
                            unfocusedBorderColor = ext.border,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("script_editor_body_input")
                    )
                }
            }
        }
    }

    // Streaming AI Edit Preview Dialog
    if (activeEditAction != null && aiEditState !is StreamingTextState.Idle) {
        AlertDialog(
            onDismissRequest = {
                if (aiEditState !is StreamingTextState.Loading && aiEditState !is StreamingTextState.Streaming) {
                    onDismissAiPreview()
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ext.champagneGold, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(activeEditAction.label, style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    when (aiEditState) {
                        is StreamingTextState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = ext.champagneGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Refining with Gemini...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is StreamingTextState.Streaming -> {
                            Text(aiEditState.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        is StreamingTextState.Success -> {
                            Text(aiEditState.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        is StreamingTextState.Error -> {
                            Text(aiEditState.message, style = MaterialTheme.typography.bodySmall, color = ext.error)
                        }
                        is StreamingTextState.Idle -> Unit
                    }
                }
            },
            confirmButton = {
                if (aiEditState is StreamingTextState.Success) {
                    if (activeEditAction.replacesFullScript) {
                        TextButton(onClick = {
                            previousContentForUndo = content
                            content = aiEditState.text.take(30_000)
                            isDirty = true
                            saveStatus = "Unsaved"
                            onDismissAiPreview()
                        }) {
                            Text("Apply to script", color = ext.champagneGold)
                        }
                    } else {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(aiEditState.text))
                            saveStatus = "Copied suggestions"
                            onDismissAiPreview()
                        }) {
                            Text("Copy suggestions", color = ext.champagneGold)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissAiPreview) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showDeleteDialog) {
        InflumanageConfirmDialog(
            title = "Delete script?",
            message = "Permanently remove \"${title.ifBlank { "Untitled Script" }}\"?",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDelete(script.id, onBack)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
