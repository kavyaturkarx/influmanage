package com.example.feature.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.UiState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanageSearchBar
import com.example.core.design.InflumanageSectionHeader
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import com.example.data.models.PlannerOptions
import java.util.Calendar

private enum class PlannerViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day"),
    LIST("List")
}

@Composable
fun ContentPlannerScreen(
    profile: CreatorProfile,
    plannerState: UiState<List<PlannerItem>>,
    tasksState: UiState<List<CreatorTask>>,
    queuedIdeas: List<ContentIdea>,
    scripts: List<CreatorScript>,
    isSaving: Boolean,
    onCreateItem: (PlannerItem, () -> Unit) -> Unit,
    onUpdateItem: (String, PlannerItem, () -> Unit) -> Unit,
    onAdvanceStatus: (PlannerItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onImportQueuedIdea: (ContentIdea, String) -> Unit,
    onCreateTask: (CreatorTask, () -> Unit) -> Unit,
    onToggleTask: (CreatorTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenTeleprompter: (String?) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val todayIso = remember { PlannerDateUtils.todayIso() }
    val nowCal = remember { Calendar.getInstance() }
    val currentMonthPrefix = remember { PlannerDateUtils.currentMonthPrefix() }

    var activeMode by remember { mutableStateOf(PlannerViewMode.MONTH) }
    var displayYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    var selectedDate by remember { mutableStateOf(todayIso) }

    var listQuery by remember { mutableStateOf("") }
    var listStatusFilter by remember { mutableStateOf("All") }

    var showItemSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PlannerItem?>(null) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<PlannerItem?>(null) }

    val items = (plannerState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val itemsByDate = remember(items) {
        items.filter { it.scheduledDate.isNotBlank() }.groupBy { it.scheduledDate }
    }
    val publishedThisMonth = remember(items, currentMonthPrefix) {
        items.count { it.status == "Published" && it.scheduledDate.startsWith(currentMonthPrefix) }
    }
    val upcomingCount = remember(items, todayIso) {
        items.count { it.status != "Published" && it.scheduledDate >= todayIso }
    }
    val activeTasksCount = remember(tasks) { tasks.count { !it.completed } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            InflumanageTopBar(
                title = "Content Planner",
                subtitle = "$publishedThisMonth / ${profile.monthlyContentGoal} published this month",
                actions = {
                    IconButton(
                        onClick = { onOpenTeleprompter(null) },
                        modifier = Modifier.testTag("planner_open_teleprompter")
                    ) {
                        Icon(
                            Icons.Outlined.RecordVoiceOver,
                            contentDescription = "Open Teleprompter",
                            tint = ext.champagneGold
                        )
                    }
                }
            )

            // 4 Calendar view mode tabs
            TabRow(
                selectedTabIndex = activeMode.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeMode.ordinal]),
                        color = ext.champagneGold
                    )
                }
            ) {
                PlannerViewMode.entries.forEach { mode ->
                    Tab(
                        selected = activeMode == mode,
                        onClick = { activeMode = mode },
                        text = {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeMode == mode) MaterialTheme.colorScheme.onSurface else ext.mutedText
                            )
                        },
                        modifier = Modifier.testTag("planner_tab_${mode.name.lowercase()}")
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (plannerState) {
                    is UiState.Loading -> InflumanageLoadingState("Loading schedule...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) {
                        InflumanageErrorState(message = plannerState.message)
                    }
                    is UiState.Success -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary row
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InflumanageStatCard(
                                        label = "Published",
                                        value = "$publishedThisMonth",
                                        subtitle = "of ${profile.monthlyContentGoal} goal",
                                        accentGold = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InflumanageStatCard(
                                        label = "Upcoming",
                                        value = "$upcomingCount",
                                        subtitle = "scheduled",
                                        modifier = Modifier.weight(1f)
                                    )
                                    InflumanageStatCard(
                                        label = "Tasks",
                                        value = "$activeTasksCount",
                                        subtitle = "open",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Queued ideas from AI Idea Studio
                            if (queuedIdeas.isNotEmpty()) {
                                item {
                                    InflumanageCard(
                                        backgroundColor = ext.goldTint,
                                        borderColor = ext.champagneGold.copy(alpha = 0.45f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Queued from Idea Studio (${queuedIdeas.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            InflumanageStatusBadge("READY", isGold = true)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        queuedIdeas.take(3).forEach { idea ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        idea.title,
                                                        style = MaterialTheme.typography.bodyMedium,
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
                                                TextButton(
                                                    onClick = { onImportQueuedIdea(idea, selectedDate) }
                                                ) {
                                                    Text("Schedule", color = ext.champagneGold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Mode-specific calendar controls
                            when (activeMode) {
                                PlannerViewMode.MONTH -> {
                                    item {
                                        PlannerMonthCalendar(
                                            displayYear = displayYear,
                                            displayMonthZeroBased = displayMonth,
                                            selectedDate = selectedDate,
                                            todayIso = todayIso,
                                            itemsByDate = itemsByDate,
                                            onPreviousMonth = {
                                                if (displayMonth == 0) {
                                                    displayMonth = 11
                                                    displayYear -= 1
                                                } else displayMonth -= 1
                                            },
                                            onNextMonth = {
                                                if (displayMonth == 11) {
                                                    displayMonth = 0
                                                    displayYear += 1
                                                } else displayMonth += 1
                                            },
                                            onSelectDate = { selectedDate = it }
                                        )
                                    }
                                }

                                PlannerViewMode.WEEK -> {
                                    item {
                                        PlannerWeekStrip(
                                            selectedDate = selectedDate,
                                            todayIso = todayIso,
                                            itemsByDate = itemsByDate,
                                            onPreviousWeek = { selectedDate = PlannerDateUtils.shiftDays(selectedDate, -7) },
                                            onNextWeek = { selectedDate = PlannerDateUtils.shiftDays(selectedDate, 7) },
                                            onSelectDate = { selectedDate = it }
                                        )
                                    }
                                }

                                PlannerViewMode.DAY -> {
                                    item {
                                        val count = itemsByDate[selectedDate]?.size ?: 0
                                        PlannerDayHeader(
                                            selectedDate = selectedDate,
                                            itemCount = count,
                                            onPreviousDay = { selectedDate = PlannerDateUtils.shiftDays(selectedDate, -1) },
                                            onNextDay = { selectedDate = PlannerDateUtils.shiftDays(selectedDate, 1) }
                                        )
                                    }
                                }

                                PlannerViewMode.LIST -> {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            InflumanageSearchBar(
                                                query = listQuery,
                                                onQueryChange = { listQuery = it },
                                                placeholder = "Search planned content...",
                                                testTag = "planner_search_bar"
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf("All").plus(PlannerOptions.statuses).forEach { st ->
                                                    InflumanageFilterChip(
                                                        label = st,
                                                        selected = listStatusFilter == st,
                                                        onClick = { listStatusFilter = st }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Filtered item list for active mode
                            val visibleItems = when (activeMode) {
                                PlannerViewMode.MONTH, PlannerViewMode.DAY ->
                                    itemsByDate[selectedDate].orEmpty().sortedBy { it.scheduledTime }
                                PlannerViewMode.WEEK -> {
                                    val weekSet = PlannerDateUtils.buildWeekDates(selectedDate).toSet()
                                    items.filter { it.scheduledDate in weekSet }
                                        .sortedWith(compareBy({ it.scheduledDate }, { it.scheduledTime }))
                                }
                                PlannerViewMode.LIST -> {
                                    items.filter { item ->
                                        val statusMatch = listStatusFilter == "All" || item.status == listStatusFilter
                                        val q = listQuery.trim().lowercase()
                                        val qMatch = q.isEmpty() ||
                                            item.title.lowercase().contains(q) ||
                                            item.platform.lowercase().contains(q) ||
                                            item.description.lowercase().contains(q)
                                        statusMatch && qMatch
                                    }.sortedWith(compareBy({ it.scheduledDate.ifBlank { "9999-99-99" } }, { it.scheduledTime }))
                                }
                            }

                            item {
                                val headerTitle = when (activeMode) {
                                    PlannerViewMode.MONTH, PlannerViewMode.DAY ->
                                        if (selectedDate == todayIso) "Today's schedule" else PlannerDateUtils.formatShortDate(selectedDate)
                                    PlannerViewMode.WEEK -> "This week's schedule"
                                    PlannerViewMode.LIST -> "All content (${visibleItems.size})"
                                }
                                InflumanageSectionHeader(
                                    title = headerTitle,
                                    actionLabel = "+ Add",
                                    onActionClick = {
                                        editingItem = null
                                        showItemSheet = true
                                    }
                                )
                            }

                            if (visibleItems.isEmpty()) {
                                item {
                                    InflumanageCard {
                                        InflumanageEmptyState(
                                            icon = Icons.Outlined.CalendarMonth,
                                            title = "Nothing scheduled here",
                                            message = "Add content with a workflow status and optional local reminder.",
                                            actionLabel = "Schedule content",
                                            onActionClick = {
                                                editingItem = null
                                                showItemSheet = true
                                            }
                                        )
                                    }
                                }
                            } else {
                                items(visibleItems, key = { it.id }) { item ->
                                    PlannerItemCard(
                                        item = item,
                                        onEdit = {
                                            editingItem = item
                                            showItemSheet = true
                                        },
                                        onAdvanceStatus = { onAdvanceStatus(item) },
                                        onDelete = { deletingItem = item },
                                        onOpenTeleprompter = item.sourceScriptId?.let { sId ->
                                            { onOpenTeleprompter(sId) }
                                        }
                                    )
                                }
                            }

                            // Production tasks section
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                InflumanageSectionHeader(
                                    title = "Production tasks",
                                    actionLabel = "+ Task",
                                    onActionClick = { showTaskSheet = true }
                                )
                            }

                            if (tasks.isEmpty()) {
                                item {
                                    InflumanageCard {
                                        InflumanageEmptyState(
                                            icon = Icons.Outlined.CheckCircle,
                                            title = "No production tasks yet",
                                            message = "Break down filming, editing, thumbnails, and publishing into checkable tasks.",
                                            actionLabel = "Add task",
                                            onActionClick = { showTaskSheet = true }
                                        )
                                    }
                                }
                            } else {
                                items(tasks.sortedWith(compareBy({ it.completed }, { it.dueDate.ifBlank { "9999-99-99" } })), key = { "task_${it.id}" }) { task ->
                                    TaskRowCard(
                                        task = task,
                                        onToggle = { onToggleTask(task) },
                                        onDelete = { onDeleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showItemSheet = true
            },
            containerColor = ext.charcoal,
            contentColor = ext.onCharcoal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("planner_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add content plan")
        }
    }

    if (showItemSheet) {
        PlannerItemSheet(
            initialItem = editingItem,
            defaultDate = selectedDate,
            defaultPlatform = profile.mainPlatform,
            scripts = scripts,
            isSaving = isSaving,
            onSave = { item ->
                val target = editingItem
                if (target == null) {
                    onCreateItem(item) { showItemSheet = false }
                } else {
                    onUpdateItem(target.id, item) { showItemSheet = false }
                }
            },
            onDismiss = { showItemSheet = false }
        )
    }

    if (showTaskSheet) {
        AddTaskSheet(
            defaultDate = selectedDate,
            isSaving = isSaving,
            onSave = { task -> onCreateTask(task) { showTaskSheet = false } },
            onDismiss = { showTaskSheet = false }
        )
    }

    deletingItem?.let { target ->
        InflumanageConfirmDialog(
            title = "Remove scheduled content?",
            message = "\"${target.title}\" and any linked local reminder will be removed.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteItem(target.id)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun PlannerItemCard(
    item: PlannerItem,
    onEdit: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onDelete: () -> Unit,
    onOpenTeleprompter: (() -> Unit)?
) {
    val ext = InflumanageThemeTokens.colors
    val statusColor = when (item.status) {
        "Published" -> ext.success
        "Ready" -> ext.champagneGold
        "In Progress" -> ext.warning
        else -> null
    }
    InflumanageCard(onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InflumanageStatusBadge(item.status, isGold = item.status == "Ready", tintColor = statusColor)
                InflumanageStatusBadge(item.platform)
                if (item.priority == "High") {
                    InflumanageStatusBadge("High", tintColor = ext.error)
                }
            }
            if (item.reminderEnabled) {
                Icon(
                    Icons.Outlined.NotificationsActive,
                    contentDescription = "Reminder active",
                    tint = ext.champagneGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (item.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = buildString {
                if (item.scheduledDate.isBlank()) append("Unscheduled")
                else append("${PlannerDateUtils.formatShortDate(item.scheduledDate)} • ${PlannerDateUtils.formatDisplayTime(item.scheduledTime)}")
                append(" • ${item.format}")
            },
            style = MaterialTheme.typography.labelSmall,
            color = ext.mutedText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ext.secondarySurface,
                border = BorderStroke(1.dp, ext.border),
                onClick = onAdvanceStatus
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ext.champagneGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (item.status == "Published") "Restart" else "→ ${PlannerOptions.nextStatus(item.status)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onOpenTeleprompter != null) {
                    IconButton(onClick = onOpenTeleprompter) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = "Read in Teleprompter", tint = ext.champagneGold, modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit plan", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete plan", tint = ext.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: CreatorTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    InflumanageCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = ext.champagneGold,
                    uncheckedColor = ext.mutedText
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.completed) ext.mutedText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(task.category)
                        if (task.dueDate.isNotBlank()) append(" • ${PlannerDateUtils.formatShortDate(task.dueDate)}")
                        append(" • ${task.priority}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = ext.mutedText, modifier = Modifier.size(18.dp))
            }
        }
    }
}
