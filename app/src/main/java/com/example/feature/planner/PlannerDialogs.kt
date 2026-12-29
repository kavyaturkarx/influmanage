package com.example.feature.planner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import com.example.data.models.PlannerOptions
import com.example.data.models.StudioOptions
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlannerItemSheet(
    initialItem: PlannerItem?,
    defaultDate: String,
    defaultPlatform: String,
    scripts: List<CreatorScript>,
    isSaving: Boolean,
    onSave: (PlannerItem) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(initialItem) { mutableStateOf(initialItem?.title.orEmpty()) }
    var description by remember(initialItem) { mutableStateOf(initialItem?.description.orEmpty()) }
    var checklistNotes by remember(initialItem) { mutableStateOf(initialItem?.checklistNotes.orEmpty()) }
    var platform by remember(initialItem) { mutableStateOf(initialItem?.platform ?: defaultPlatform) }
    var format by remember(initialItem) { mutableStateOf(initialItem?.format ?: StudioOptions.ideaFormats.first()) }
    var status by remember(initialItem) { mutableStateOf(initialItem?.status ?: "Idea") }
    var priority by remember(initialItem) { mutableStateOf(initialItem?.priority ?: "Medium") }
    var scheduledDate by remember(initialItem) { mutableStateOf(initialItem?.scheduledDate ?: defaultDate) }
    var scheduledTime by remember(initialItem) { mutableStateOf(initialItem?.scheduledTime ?: "10:00") }
    var reminderEnabled by remember(initialItem) { mutableStateOf(initialItem?.reminderEnabled ?: false) }
    var reminderMinutesBefore by remember(initialItem) { mutableLongStateOf(initialItem?.reminderMinutesBefore ?: 60L) }
    var sourceScriptId by remember(initialItem) { mutableStateOf(initialItem?.sourceScriptId) }
    var formError by remember { mutableStateOf<String?>(null) }
    var permissionHint by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
            permissionHint = null
        } else {
            reminderEnabled = false
            permissionHint = "Notification permission denied. Enable it in system settings to receive local reminders."
        }
    }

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
            Text(
                text = if (initialItem == null) "Schedule content" else "Edit content plan",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            InflumanageTextField(
                value = title,
                onValueChange = { title = it; formError = null },
                label = "Title",
                placeholder = "e.g., 5 Minimal Desk Lighting Tips",
                testTag = "planner_item_title_input"
            )
            Spacer(modifier = Modifier.height(12.dp))

            InflumanageTextField(
                value = description,
                onValueChange = { description = it },
                label = "Brief / Description",
                placeholder = "Key angle, hook, or deliverables...",
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Schedule date & time row
            Text("Schedule", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InflumanageSecondaryButton(
                    text = if (scheduledDate.isBlank()) "Pick date" else PlannerDateUtils.formatShortDate(scheduledDate),
                    leadingIcon = Icons.Outlined.CalendarToday,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                InflumanageSecondaryButton(
                    text = PlannerDateUtils.formatDisplayTime(scheduledTime),
                    leadingIcon = Icons.Outlined.Schedule,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
            if (scheduledDate.isNotBlank()) {
                TextButton(onClick = { scheduledDate = ""; reminderEnabled = false }) {
                    Text("Clear date (move to unscheduled)", color = ext.mutedText, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Workflow status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlannerOptions.statuses.forEach { st ->
                    InflumanageFilterChip(st, status == st, onClick = { status = st })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Platform", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CreatorOptions.platforms.take(6).forEach { p ->
                    InflumanageFilterChip(p, platform == p, onClick = { platform = p })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioOptions.ideaFormats.take(6).forEach { f ->
                    InflumanageFilterChip(f, format == f, onClick = { format = f })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Priority", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlannerOptions.priorities.forEach { pri ->
                    InflumanageFilterChip(pri, priority == pri, onClick = { priority = pri })
                }
            }

            if (scripts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Link script (for Teleprompter)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InflumanageFilterChip(
                        label = "None",
                        selected = sourceScriptId.isNullOrBlank(),
                        onClick = { sourceScriptId = null }
                    )
                    scripts.take(6).forEach { s ->
                        InflumanageFilterChip(
                            label = s.title.take(22),
                            selected = sourceScriptId == s.id,
                            onClick = { sourceScriptId = s.id }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Local reminder", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (scheduledDate.isBlank()) "Pick a scheduled date first" else "Notify before publishing time",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = reminderEnabled,
                    enabled = scheduledDate.isNotBlank(),
                    onCheckedChange = { checked ->
                        if (!checked) {
                            reminderEnabled = false
                            permissionHint = null
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            reminderEnabled = true
                            permissionHint = null
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ext.onCharcoal,
                        checkedTrackColor = ext.champagneGold
                    )
                )
            }

            if (reminderEnabled && scheduledDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlannerOptions.reminderLeadOptions.forEach { (mins, lbl) ->
                        InflumanageFilterChip(lbl, reminderMinutesBefore == mins, onClick = { reminderMinutesBefore = mins })
                    }
                }
            }

            if (permissionHint != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(permissionHint.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.warning)
            }

            Spacer(modifier = Modifier.height(12.dp))
            InflumanageTextField(
                value = checklistNotes,
                onValueChange = { checklistNotes = it },
                label = "Production checklist notes",
                placeholder = "Camera, mic, thumbnail, caption...",
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )

            if (formError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(formError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.error)
            }

            Spacer(modifier = Modifier.height(20.dp))
            InflumanagePrimaryButton(
                text = if (initialItem == null) "Save to planner" else "Update plan",
                isLoading = isSaving,
                testTag = "planner_save_button",
                onClick = {
                    if (title.trim().isEmpty()) {
                        formError = "Please enter a title."
                    } else {
                        onSave(
                            PlannerItem(
                                id = initialItem?.id.orEmpty(),
                                title = title.trim(),
                                description = description.trim(),
                                platform = platform,
                                format = format,
                                status = status,
                                priority = priority,
                                scheduledDate = scheduledDate,
                                scheduledTime = scheduledTime,
                                reminderEnabled = reminderEnabled && scheduledDate.isNotBlank(),
                                reminderMinutesBefore = reminderMinutesBefore,
                                sourceIdeaId = initialItem?.sourceIdeaId,
                                sourceScriptId = sourceScriptId,
                                checklistNotes = checklistNotes.trim()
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
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = PlannerDateUtils.toUtcDatePickerMillis(scheduledDate.ifBlank { defaultDate })
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            scheduledDate = PlannerDateUtils.formatIsoFromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set date", color = ext.champagneGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val parts = scheduledTime.split(":")
        val initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 10
        val initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Select publishing time", style = MaterialTheme.typography.titleLarge) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scheduledTime = String.format(
                            Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) {
                    Text("Set time", color = ext.champagneGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTaskSheet(
    defaultDate: String,
    isSaving: Boolean,
    onSave: (CreatorTask) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(defaultDate) }
    var category by remember { mutableStateOf("Production") }
    var priority by remember { mutableStateOf("Medium") }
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
            Text("Add production task", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(14.dp))
            InflumanageTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = "Task",
                placeholder = "e.g., Export thumbnail A/B versions",
                testTag = "task_title_input"
            )
            Spacer(modifier = Modifier.height(12.dp))
            InflumanageSecondaryButton(
                text = if (dueDate.isBlank()) "Set due date" else "Due: ${PlannerDateUtils.formatShortDate(dueDate)}",
                leadingIcon = Icons.Outlined.CalendarToday,
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlannerOptions.taskCategories.forEach { cat ->
                    InflumanageFilterChip(cat, category == cat, onClick = { category = cat })
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Priority", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlannerOptions.priorities.forEach { p ->
                    InflumanageFilterChip(p, priority == p, onClick = { priority = p })
                }
            }
            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.error)
            }
            Spacer(modifier = Modifier.height(20.dp))
            InflumanagePrimaryButton(
                text = "Save task",
                isLoading = isSaving,
                testTag = "task_save_button",
                onClick = {
                    if (title.trim().isEmpty()) {
                        errorText = "Please enter a task title."
                    } else {
                        onSave(
                            CreatorTask(
                                title = title.trim(),
                                dueDate = dueDate,
                                category = category,
                                priority = priority,
                                completed = false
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
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = PlannerDateUtils.toUtcDatePickerMillis(dueDate.ifBlank { defaultDate })
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dueDate = PlannerDateUtils.formatIsoFromUtcMillis(it) }
                        showDatePicker = false
                    }
                ) {
                    Text("Set date", color = ext.champagneGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
