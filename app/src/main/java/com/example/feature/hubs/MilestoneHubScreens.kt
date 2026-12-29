package com.example.feature.hubs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageSectionHeader
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.StudioOptions

@Composable
fun CreateHubScreen(
    profile: CreatorProfile,
    ideas: List<ContentIdea>,
    scripts: List<CreatorScript>,
    messageCount: Int,
    onOpenIdeaStudio: () -> Unit,
    onOpenScriptStudio: () -> Unit,
    onOpenScriptEditor: (String) -> Unit,
    onOpenCreatorBrain: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Create Studio",
            subtitle = "AI powered by Gemini • ${profile.niche}"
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InflumanageStatCard(
                            label = "Ideas",
                            value = "${ideas.size}",
                            subtitle = "saved",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenIdeaStudio
                        )
                        InflumanageStatCard(
                            label = "Scripts",
                            value = "${scripts.size}",
                            subtitle = "in studio",
                            accentGold = true,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenScriptStudio
                        )
                        InflumanageStatCard(
                            label = "Brain",
                            value = "$messageCount",
                            subtitle = "messages",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCreatorBrain
                        )
                    }
                }

                item {
                    StudioToolCard(
                        icon = Icons.Outlined.Lightbulb,
                        title = "AI Idea Studio",
                        badge = "ACTIVE",
                        description = "Generate structured ideas with hooks, thumbnail concepts, outlines, and CTAs. Filter, save, and convert straight into scripts.",
                        onClick = onOpenIdeaStudio,
                        testTag = "open_idea_studio_card"
                    )
                }

                item {
                    StudioToolCard(
                        icon = Icons.Outlined.Description,
                        title = "Script Studio",
                        badge = "ACTIVE",
                        description = "Stream full scripts, auto-save drafts, track speaking duration, organize into folders, and apply 11 AI editing tools.",
                        onClick = onOpenScriptStudio,
                        testTag = "open_script_studio_card"
                    )
                }

                item {
                    StudioToolCard(
                        icon = Icons.Outlined.Psychology,
                        title = "Creator Brain",
                        badge = "ACTIVE",
                        description = "Chat with your personal strategist grounded in your saved profile and goals. Bookmark replies or turn them into ideas and scripts.",
                        onClick = onOpenCreatorBrain,
                        testTag = "open_creator_brain_card"
                    )
                }

                if (scripts.isNotEmpty()) {
                    item {
                        InflumanageSectionHeader(
                            title = "Recent scripts",
                            actionLabel = "See all",
                            onActionClick = onOpenScriptStudio
                        )
                    }
                    items(scripts.take(3), key = { it.id }) { script ->
                        InflumanageCard(onClick = { onOpenScriptEditor(script.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        script.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${script.folder} • ${script.wordCount} words • ~${StudioOptions.formatDuration(script.estimatedSeconds)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = ext.champagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (ideas.isNotEmpty()) {
                    item {
                        InflumanageSectionHeader(
                            title = "Recent saved ideas",
                            actionLabel = "Manage",
                            onActionClick = onOpenIdeaStudio
                        )
                    }
                    items(ideas.take(3), key = { it.id }) { idea ->
                        InflumanageCard(onClick = onOpenIdeaStudio) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        idea.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${idea.platform} • ${idea.contentFormat}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                if (idea.queuedForPlanner) {
                                    InflumanageStatusBadge("Queued", tintColor = ext.success)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    icon: ImageVector,
    title: String,
    badge: String,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    val ext = InflumanageThemeTokens.colors
    InflumanageCard(onClick = onClick, testTag = testTag) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.goldTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ext.champagneGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    InflumanageStatusBadge(label = badge, isGold = true)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
