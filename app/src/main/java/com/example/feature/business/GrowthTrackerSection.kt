package com.example.feature.business

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.UiState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageSectionHeader
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.BusinessOptions
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerDateUtils

@Composable
fun GrowthTrackerTab(
    defaultPlatform: String,
    snapshotsState: UiState<List<GrowthSnapshot>>,
    onOpenAdd: () -> Unit,
    onDelete: (String) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var selectedPlatform by remember { mutableStateOf("All") }

    when (snapshotsState) {
        is UiState.Loading -> InflumanageLoadingState("Loading growth snapshots...")
        is UiState.Error -> Column(Modifier.padding(16.dp)) { InflumanageErrorState(snapshotsState.message) }
        is UiState.Success -> {
            val allSnapshots = snapshotsState.data
            val filtered = remember(allSnapshots, selectedPlatform) {
                if (selectedPlatform == "All") allSnapshots
                else allSnapshots.filter { it.platform == selectedPlatform }
            }
            val latestByPlatform = remember(allSnapshots) {
                allSnapshots.groupBy { it.platform }.mapValues { (_, list) ->
                    list.maxByOrNull { it.snapshotDate }!!
                }
            }
            val totalFollowers = remember(latestByPlatform, selectedPlatform) {
                if (selectedPlatform == "All") latestByPlatform.values.sumOf { it.followers }
                else latestByPlatform[selectedPlatform]?.followers ?: 0L
            }
            val chartSeries = remember(filtered, selectedPlatform, defaultPlatform) {
                val targetPlatform = when {
                    selectedPlatform != "All" -> selectedPlatform
                    latestByPlatform.containsKey(defaultPlatform) -> defaultPlatform
                    else -> allSnapshots.firstOrNull()?.platform
                }
                if (targetPlatform == null) emptyList()
                else allSnapshots.filter { it.platform == targetPlatform }.sortedBy { it.snapshotDate }
            }
            val followerDelta = remember(chartSeries) {
                if (chartSeries.size < 2) null
                else chartSeries.last().followers - chartSeries[chartSeries.lastIndex - 1].followers
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InflumanageStatCard(
                            label = if (selectedPlatform == "All") "Total Audience" else "$selectedPlatform",
                            value = BusinessOptions.formatCount(totalFollowers),
                            subtitle = if (allSnapshots.isEmpty()) "No snapshots yet" else "${latestByPlatform.size} platform(s)",
                            accentGold = true,
                            modifier = Modifier.weight(1f)
                        )
                        InflumanageStatCard(
                            label = "Last Change",
                            value = when {
                                followerDelta == null -> "—"
                                followerDelta >= 0L -> "+${BusinessOptions.formatCount(followerDelta)}"
                                else -> BusinessOptions.formatCount(followerDelta)
                            },
                            subtitle = if (followerDelta == null) "Need 2+ entries" else chartSeries.lastOrNull()?.platform.orEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All").plus(BusinessOptions.growthPlatforms).forEach { p ->
                            InflumanageFilterChip(p, selectedPlatform == p, onClick = { selectedPlatform = p })
                        }
                    }
                }

                if (chartSeries.isNotEmpty()) {
                    item {
                        InflumanageCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${chartSeries.first().platform} follower trend",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                InflumanageStatusBadge("MANUAL", isGold = true)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            GrowthTrendLineChart(snapshotsAscending = chartSeries)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Entered manually — no live social API connection is active.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }

                item {
                    InflumanageSectionHeader(
                        title = "Logged snapshots (${filtered.size})",
                        actionLabel = "+ Log",
                        onActionClick = onOpenAdd
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        InflumanageCard {
                            InflumanageEmptyState(
                                icon = Icons.Outlined.TrendingUp,
                                title = "No growth data logged yet",
                                message = "Record periodic follower, view, and engagement snapshots honestly to see real trends.",
                                actionLabel = "Log snapshot",
                                onActionClick = onOpenAdd
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { snap ->
                        InflumanageCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InflumanageStatusBadge(snap.platform, isGold = true)
                                    InflumanageStatusBadge(PlannerDateUtils.formatShortDate(snap.snapshotDate))
                                }
                                IconButton(onClick = { onDelete(snap.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete snapshot", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricCell("Followers", BusinessOptions.formatCount(snap.followers))
                                MetricCell("Views", BusinessOptions.formatCount(snap.views))
                                MetricCell("Eng. Rate", "${String.format("%.1f", snap.engagementRate)}%")
                                MetricCell("Posts", "${snap.postsCount}")
                            }
                            if (snap.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(snap.notes, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    val ext = InflumanageThemeTokens.colors
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddGrowthSnapshotSheet(
    defaultPlatform: String,
    isSaving: Boolean,
    onSave: (GrowthSnapshot) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var platform by remember { mutableStateOf(defaultPlatform.takeIf { it in BusinessOptions.growthPlatforms } ?: "YouTube") }
    var dateIso by remember { mutableStateOf(PlannerDateUtils.todayIso()) }
    var followers by remember { mutableStateOf("") }
    var views by remember { mutableStateOf("") }
    var engagement by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text("Log growth snapshot", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BusinessOptions.growthPlatforms.forEach { p ->
                    InflumanageFilterChip(p, platform == p, onClick = { platform = p })
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            InflumanageSecondaryButton(
                text = "Date: ${PlannerDateUtils.formatShortDate(dateIso)}",
                leadingIcon = Icons.Outlined.CalendarToday,
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InflumanageTextField(
                    value = followers,
                    onValueChange = { followers = it.filter { c -> c.isDigit() }; errorText = null },
                    label = "Followers",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    testTag = "growth_followers_input"
                )
                InflumanageTextField(
                    value = views,
                    onValueChange = { views = it.filter { c -> c.isDigit() } },
                    label = "Total Views",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InflumanageTextField(
                    value = engagement,
                    onValueChange = { engagement = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Eng. Rate (%)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                InflumanageTextField(
                    value = posts,
                    onValueChange = { posts = it.filter { c -> c.isDigit() } },
                    label = "Posts Count",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            InflumanageTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                placeholder = "What drove growth this period?",
                singleLine = false,
                minLines = 2
            )
            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.error)
            }
            Spacer(modifier = Modifier.height(20.dp))
            InflumanagePrimaryButton(
                text = "Save snapshot",
                isLoading = isSaving,
                testTag = "growth_save_button",
                onClick = {
                    val fCount = followers.toLongOrNull()
                    if (fCount == null) {
                        errorText = "Enter your current follower count."
                    } else {
                        onSave(
                            GrowthSnapshot(
                                platform = platform,
                                snapshotDate = dateIso,
                                followers = fCount,
                                views = views.toLongOrNull() ?: 0L,
                                engagementRate = (engagement.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                postsCount = posts.toLongOrNull() ?: 0L,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = PlannerDateUtils.toUtcDatePickerMillis(dateIso))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateIso = PlannerDateUtils.formatIsoFromUtcMillis(it) }
                    showDatePicker = false
                }) { Text("Set date", color = ext.champagneGold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
