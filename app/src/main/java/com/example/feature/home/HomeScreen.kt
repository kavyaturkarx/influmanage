package com.example.feature.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.AppPreferencesRepository
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSectionHeader
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.FinanceEntry
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import com.example.data.models.StudioOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.text.style.TextDecoration
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class QuickActionItem(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: CreatorProfile,
    recentIdeas: List<ContentIdea>,
    recentScripts: List<CreatorScript>,
    plannerItems: List<PlannerItem>,
    tasks: List<CreatorTask>,
    brandDeals: List<BrandDeal>,
    financeEntries: List<FinanceEntry>,
    currencyCode: String,
    isSavingGoals: Boolean,
    onNavigateCreate: () -> Unit,
    onOpenIdeaStudio: () -> Unit,
    onOpenScriptStudio: () -> Unit,
    onOpenScriptEditor: (String) -> Unit,
    onOpenCreatorBrain: () -> Unit,
    onOpenTeleprompter: () -> Unit,
    onToggleTask: (CreatorTask) -> Unit,
    onNavigatePlanner: () -> Unit,
    onNavigateBusinessTab: (Int) -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateSettings: () -> Unit,
    onUpdateGoals: (contentGoal: Long, followerGoal: Long, objective: String, onSuccess: () -> Unit) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var showGoalsSheet by remember { mutableStateOf(false) }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val dateLabel = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    }
    val firstName = remember(profile.fullName) {
        profile.fullName.trim().substringBefore(" ").ifEmpty { "Creator" }
    }
    val currencySymbol = AppPreferencesRepository.currencySymbol(currencyCode)
    val formattedFollowerGoal = remember(profile.monthlyFollowerGoal) {
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(profile.monthlyFollowerGoal)
    }

    val todayIso = remember { PlannerDateUtils.todayIso() }
    val currentMonthPrefix = remember { PlannerDateUtils.currentMonthPrefix() }
    val publishedThisMonth = remember(plannerItems, currentMonthPrefix) {
        plannerItems.count { it.status == "Published" && it.scheduledDate.startsWith(currentMonthPrefix) }
    }
    val progressFraction = remember(publishedThisMonth, profile.monthlyContentGoal) {
        if (profile.monthlyContentGoal <= 0L) 0f
        else (publishedThisMonth.toFloat() / profile.monthlyContentGoal.toFloat()).coerceIn(0f, 1f)
    }
    val todayPlannerItems = remember(plannerItems, todayIso) {
        plannerItems.filter { it.scheduledDate == todayIso }.sortedBy { it.scheduledTime }
    }
    val openTasks = remember(tasks) {
        tasks.filter { !it.completed }.sortedBy { it.dueDate.ifBlank { "9999-99-99" } }
    }

    val activeDealsCount = remember(brandDeals) { brandDeals.count { it.stage != "Paid" } }
    val scopedFinance = remember(financeEntries, currencyCode) {
        financeEntries.filter { it.currencyCode == currencyCode }
    }
    val netProfit = remember(scopedFinance) {
        val inc = scopedFinance.filter { it.entryType == "Income" && it.paymentStatus == "Received" }.sumOf { it.amount }
        val exp = scopedFinance.filter { it.entryType == "Expense" && it.paymentStatus != "Pending" }.sumOf { it.amount }
        inc - exp
    }

    val quickActions = remember(onOpenIdeaStudio, onOpenScriptStudio, onOpenCreatorBrain, onOpenTeleprompter, onNavigatePlanner, onNavigateBusinessTab) {
        listOf(
            QuickActionItem("Generate Idea", Icons.Outlined.Lightbulb, onOpenIdeaStudio, "qa_generate_idea"),
            QuickActionItem("Write Script", Icons.Outlined.Description, onOpenScriptStudio, "qa_write_script"),
            QuickActionItem("Creator Brain", Icons.Outlined.Psychology, onOpenCreatorBrain, "qa_creator_brain"),
            QuickActionItem("Add Content", Icons.Outlined.CalendarToday, onNavigatePlanner, "qa_add_content"),
            QuickActionItem("Teleprompter", Icons.Outlined.RecordVoiceOver, onOpenTeleprompter, "qa_teleprompter"),
            QuickActionItem("Brand Deal", Icons.Outlined.Handshake, { onNavigateBusinessTab(1) }, "qa_brand_deal"),
            QuickActionItem("Add Income", Icons.Outlined.AccountBalanceWallet, { onNavigateBusinessTab(2) }, "qa_add_income"),
            QuickActionItem("Track Growth", Icons.Outlined.TrendingUp, { onNavigateBusinessTab(0) }, "qa_track_growth")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateProfile),
                        shape = CircleShape,
                        color = ext.goldTint,
                        border = BorderStroke(1.dp, ext.champagneGold.copy(alpha = 0.5f))
                    ) {
                        if (!profile.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = "Creator profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = firstName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.champagneGold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greeting, $firstName",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenCreatorBrain,
                        modifier = Modifier.testTag("home_creator_brain_shortcut")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = "Open Creator Brain hub",
                            tint = ext.champagneGold
                        )
                    }
                    IconButton(
                        onClick = onNavigateSettings,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notification settings",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Creator Focus Banner
            item {
                InflumanageCard(
                    backgroundColor = ext.goldTint,
                    borderColor = ext.champagneGold.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InflumanageStatusBadge(label = "INFLUMANAGE • LIVE WORKSPACE", isGold = true)
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = profile.primaryObjective,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${profile.niche} • ${profile.mainPlatform} • ${profile.experienceLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Quick Actions
            item {
                Column {
                    InflumanageSectionHeader(title = "Quick actions")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickActions) { action ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = action.onClick)
                                    .testTag(action.testTag),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = null,
                                        tint = ext.champagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Monthly Creator Goals (Live Firestore persistence in Milestone 1)
            item {
                InflumanageCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monthly creator goals",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Saved in your private cloud profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                        IconButton(
                            onClick = { showGoalsSheet = true },
                            modifier = Modifier.testTag("edit_goals_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit monthly creator goals",
                                tint = ext.champagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Content progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$publishedThisMonth / ${profile.monthlyContentGoal} published",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = ext.champagneGold,
                        trackColor = ext.secondarySurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InflumanageStatCard(
                            label = "Content Target",
                            value = "${profile.monthlyContentGoal}",
                            subtitle = "pieces / month",
                            modifier = Modifier.weight(1f),
                            onClick = { showGoalsSheet = true }
                        )
                        InflumanageStatCard(
                            label = "Growth Target",
                            value = "+$formattedFollowerGoal",
                            subtitle = "followers / month",
                            accentGold = true,
                            modifier = Modifier.weight(1f),
                            onClick = { showGoalsSheet = true }
                        )
                    }
                }
            }

            // 4. Financial & Brand Deal Overview (Live Firestore calculations)
            item {
                Column {
                    InflumanageSectionHeader(
                        title = "Business overview",
                        actionLabel = "Business",
                        onActionClick = { onNavigateBusinessTab(0) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InflumanageStatCard(
                            label = "Active Deals",
                            value = "$activeDealsCount",
                            subtitle = if (brandDeals.isEmpty()) "No deals logged" else "of ${brandDeals.size} total",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateBusinessTab(1) }
                        )
                        InflumanageStatCard(
                            label = "Net Finance",
                            value = BusinessOptions.formatMoney(netProfit, currencyCode),
                            subtitle = if (scopedFinance.isEmpty()) "No $currencyCode entries" else "received minus paid",
                            accentGold = netProfit > 0.0,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateBusinessTab(2) }
                        )
                    }
                }
            }

            // 5. Today's Tasks & Upcoming Content
            item {
                Column {
                    InflumanageSectionHeader(
                        title = "Today's tasks & schedule",
                        actionLabel = "Planner",
                        onActionClick = onNavigatePlanner
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (todayPlannerItems.isEmpty() && openTasks.isEmpty()) {
                        InflumanageCard {
                            InflumanageEmptyState(
                                icon = Icons.Outlined.CheckCircle,
                                title = "Nothing scheduled for today",
                                message = "Schedule your next video or add production tasks in Content Planner.",
                                actionLabel = "Open Planner",
                                onActionClick = onNavigatePlanner
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            todayPlannerItems.take(3).forEach { item ->
                                InflumanageCard(onClick = onNavigatePlanner) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${PlannerDateUtils.formatDisplayTime(item.scheduledTime)} • ${item.platform} • ${item.format}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        InflumanageStatusBadge(
                                            item.status,
                                            isGold = item.status == "Ready",
                                            tintColor = if (item.status == "Published") ext.success else null
                                        )
                                    }
                                }
                            }
                            openTasks.take(3).forEach { task ->
                                InflumanageCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = task.completed,
                                            onCheckedChange = { onToggleTask(task) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = ext.champagneGold,
                                                uncheckedColor = ext.mutedText
                                            )
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                task.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${task.category}${if (task.dueDate.isNotBlank()) " • ${PlannerDateUtils.formatShortDate(task.dueDate)}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Recent Saved Ideas & Scripts (Live Firestore data)
            item {
                Column {
                    InflumanageSectionHeader(
                        title = "Recent ideas & scripts",
                        actionLabel = "Create",
                        onActionClick = onNavigateCreate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (recentIdeas.isEmpty() && recentScripts.isEmpty()) {
                        InflumanageCard {
                            InflumanageEmptyState(
                                icon = Icons.Outlined.AutoAwesome,
                                title = "No ideas or scripts yet",
                                message = "Generate your first idea or write a script with Gemini in Create Studio.",
                                actionLabel = "Open Idea Studio",
                                onActionClick = onOpenIdeaStudio
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentScripts.take(2).forEach { script ->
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
                                                "Script • ${script.wordCount} words • ~${StudioOptions.formatDuration(script.estimatedSeconds)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        InflumanageStatusBadge(script.folder, isGold = true)
                                    }
                                }
                            }
                            recentIdeas.take(2).forEach { idea ->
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
                                                "Idea • ${idea.platform} • ${idea.contentFormat}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        InflumanageStatusBadge(
                                            if (idea.queuedForPlanner) "Queued" else "Saved",
                                            tintColor = if (idea.queuedForPlanner) ext.success else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Weekly Productivity Snapshot (Live Firestore counters)
            item {
                val totalPublished = remember(plannerItems) { plannerItems.count { it.status == "Published" } }
                val completedTasks = remember(tasks) { tasks.count { it.completed } }
                InflumanageCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Workspace productivity",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        InflumanageStatusBadge(label = "LIVE", isGold = true)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InflumanageStatCard(
                            label = "Ideas",
                            value = "${recentIdeas.size}",
                            subtitle = "saved",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenIdeaStudio
                        )
                        InflumanageStatCard(
                            label = "Scripts",
                            value = "${recentScripts.size}",
                            subtitle = "drafts",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenScriptStudio
                        )
                        InflumanageStatCard(
                            label = "Published",
                            value = "$totalPublished",
                            subtitle = "done",
                            accentGold = totalPublished > 0,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigatePlanner
                        )
                        InflumanageStatCard(
                            label = "Tasks",
                            value = "$completedTasks",
                            subtitle = "checked",
                            modifier = Modifier.weight(1f),
                            onClick = onNavigatePlanner
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Every figure reflects real records stored in your private Firestore workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showGoalsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var contentGoalInput by remember(profile) { mutableStateOf(profile.monthlyContentGoal.toString()) }
        var followerGoalInput by remember(profile) { mutableStateOf(profile.monthlyFollowerGoal.toString()) }
        var selectedObjective by remember(profile) { mutableStateOf(profile.primaryObjective) }
        var formError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showGoalsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Update monthly goals",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Changes sync immediately with your Firestore profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                InflumanageTextField(
                    value = contentGoalInput,
                    onValueChange = { contentGoalInput = it.filter { c -> c.isDigit() }.take(3); formError = null },
                    label = "Monthly content pieces (1 - 300)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "goals_content_input"
                )
                Spacer(modifier = Modifier.height(12.dp))
                InflumanageTextField(
                    value = followerGoalInput,
                    onValueChange = { followerGoalInput = it.filter { c -> c.isDigit() }.take(9); formError = null },
                    label = "Monthly follower growth target",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "goals_follower_input"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Primary objective",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CreatorOptions.objectives.forEach { objective ->
                        InflumanageFilterChip(
                            label = objective,
                            selected = selectedObjective == objective,
                            onClick = { selectedObjective = objective }
                        )
                    }
                }
                if (formError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.error
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                InflumanagePrimaryButton(
                    text = "Save goals",
                    isLoading = isSavingGoals,
                    testTag = "save_goals_button",
                    onClick = {
                        val content = contentGoalInput.toLongOrNull()
                        val follower = followerGoalInput.toLongOrNull() ?: 0L
                        if (content == null || content !in 1..300) {
                            formError = "Content target must be between 1 and 300."
                        } else if (follower !in 0..100_000_000) {
                            formError = "Follower target must be valid."
                        } else {
                            onUpdateGoals(content, follower, selectedObjective) {
                                showGoalsSheet = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
