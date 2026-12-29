package com.example.feature.creatorbrain

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.StreamingTextState
import com.example.core.common.UiState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.BrainMessage
import com.example.data.models.CreatorProfile
import com.example.data.models.StudioOptions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorBrainScreen(
    profile: CreatorProfile,
    messagesState: UiState<List<BrainMessage>>,
    streamingState: StreamingTextState,
    onSendMessage: (String) -> Unit,
    onToggleSave: (BrainMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onClearConversation: () -> Unit,
    onConvertToIdea: (BrainMessage) -> Unit,
    onConvertToScript: (BrainMessage) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    BackHandler(onBack = onBack)

    var input by remember { mutableStateOf("") }
    var savedOnly by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val displayed = remember(allMessages, savedOnly) {
        if (savedOnly) allMessages.filter { it.saved } else allMessages
    }

    val isSending = streamingState is StreamingTextState.Loading || streamingState is StreamingTextState.Streaming

    LaunchedEffect(displayed.size, streamingState) {
        if (displayed.isNotEmpty() && !savedOnly) {
            listState.animateScrollToItem(displayed.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Creator Brain",
            subtitle = "AI strategist • ${profile.niche} (${profile.mainPlatform})",
            onBackClick = onBack,
            actions = {
                if (allMessages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("brain_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Clear conversation",
                            tint = ext.mutedText
                        )
                    }
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InflumanageFilterChip("All", !savedOnly, onClick = { savedOnly = false })
            InflumanageFilterChip(
                "Saved (${allMessages.count { it.saved }})",
                savedOnly,
                onClick = { savedOnly = true }
            )
            Spacer(modifier = Modifier.weight(1f))
            InflumanageStatusBadge("No live social API", isGold = false)
        }

        HorizontalDivider(color = ext.border)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (messagesState) {
                is UiState.Loading -> InflumanageLoadingState("Loading Creator Brain...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) {
                    InflumanageErrorState(message = messagesState.message)
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (displayed.isEmpty() && !isSending) {
                            item {
                                InflumanageCard(
                                    backgroundColor = ext.goldTint,
                                    borderColor = ext.champagneGold.copy(alpha = 0.45f)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.Psychology,
                                            contentDescription = null,
                                            tint = ext.champagneGold,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Ask anything about your creator business",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Creator Brain reads your saved profile, goals, and recent idea/script titles to tailor advice. It does not connect to external social media analytics.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!savedOnly) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StudioOptions.brainStarterPrompts.forEach { prompt ->
                                                InflumanageFilterChip(
                                                    label = prompt,
                                                    selected = false,
                                                    onClick = { onSendMessage(prompt) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(displayed, key = { it.id }) { message ->
                            BrainMessageBubble(
                                message = message,
                                onToggleSave = { onToggleSave(message) },
                                onCopy = { clipboard.setText(AnnotatedString(message.text)) },
                                onToIdea = { onConvertToIdea(message) },
                                onToScript = { onConvertToScript(message) },
                                onDelete = { onDeleteMessage(message.id) }
                            )
                        }

                        if (streamingState is StreamingTextState.Loading) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            color = ext.champagneGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            "Thinking...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (streamingState is StreamingTextState.Streaming) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.champagneGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    Text(
                                        text = streamingState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        if (streamingState is StreamingTextState.Error) {
                            item {
                                InflumanageErrorState(
                                    message = streamingState.message,
                                    onRetry = onDismissError
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = ext.border)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(4000) },
                placeholder = { Text("Ask Creator Brain...", color = ext.mutedText) },
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ext.champagneGold,
                    unfocusedBorderColor = ext.border,
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("brain_message_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (input.isNotBlank() && !isSending) ext.charcoal else ext.secondarySurface
            ) {
                IconButton(
                    enabled = input.isNotBlank() && !isSending,
                    onClick = {
                        val toSend = input.trim()
                        input = ""
                        onSendMessage(toSend)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("brain_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (input.isNotBlank() && !isSending) ext.onCharcoal else ext.mutedText
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        InflumanageConfirmDialog(
            title = "Clear conversation?",
            message = "This permanently deletes all Creator Brain messages from your account.",
            confirmText = "Clear all",
            destructive = true,
            onConfirm = {
                showClearDialog = false
                onClearConversation()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun BrainMessageBubble(
    message: BrainMessage,
    onToggleSave: () -> Unit,
    onCopy: () -> Unit,
    onToIdea: () -> Unit,
    onToScript: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val isUser = message.role == "user"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isUser) ext.charcoal else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, ext.border),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) ext.onCharcoal else MaterialTheme.colorScheme.onSurface
                )
                if (!isUser) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = ext.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleSave) {
                            Icon(
                                imageVector = if (message.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save useful response",
                                tint = if (message.saved) ext.champagneGold else ext.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Copy response",
                                tint = ext.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onToIdea) {
                            Icon(
                                Icons.Outlined.Lightbulb,
                                contentDescription = "Convert response to idea",
                                tint = ext.champagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onToScript) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = "Convert response to script",
                                tint = ext.champagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete message",
                                tint = ext.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
