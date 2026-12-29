package com.example

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.core.notifications.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorTask
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import com.example.data.models.PlannerOptions
import com.example.data.repositories.IdeaDataSource
import com.example.data.repositories.PlannerDataSource
import com.example.data.repositories.TaskDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ProductivityViewModel(
    private val appContext: Context,
    private val userId: String,
    private val plannerRepository: PlannerDataSource,
    private val taskRepository: TaskDataSource,
    private val ideaRepository: IdeaDataSource
) : ViewModel() {

    private val _plannerState = MutableStateFlow<UiState<List<PlannerItem>>>(UiState.Loading)
    val plannerState: StateFlow<UiState<List<PlannerItem>>> = _plannerState.asStateFlow()

    private val _tasksState = MutableStateFlow<UiState<List<CreatorTask>>>(UiState.Loading)
    val tasksState: StateFlow<UiState<List<CreatorTask>>> = _tasksState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var remindersGloballyEnabled = true

    init {
        viewModelScope.launch {
            plannerRepository.observePlannerItems(userId)
                .catch { error ->
                    _plannerState.value = UiState.Error(friendlyFirestoreMessage(error))
                }
                .collect { items ->
                    _plannerState.value = UiState.Success(items)
                }
        }
        viewModelScope.launch {
            taskRepository.observeTasks(userId)
                .catch { error ->
                    _tasksState.value = UiState.Error(friendlyFirestoreMessage(error))
                }
                .collect { tasks ->
                    _tasksState.value = UiState.Success(tasks)
                }
        }
    }

    fun updateGlobalRemindersEnabled(enabled: Boolean) {
        remindersGloballyEnabled = enabled
        val currentItems = (_plannerState.value as? UiState.Success)?.data.orEmpty()
        if (!enabled) {
            ReminderScheduler.cancelAllReminders(appContext)
        } else {
            currentItems.forEach { ReminderScheduler.syncReminder(appContext, it, true) }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun createPlannerItem(item: PlannerItem, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            plannerRepository.createItem(item)
                .onSuccess { newId ->
                    ReminderScheduler.syncReminder(appContext, item.copy(id = newId), remindersGloballyEnabled)
                    _toastMessage.value = if (item.reminderEnabled && remindersGloballyEnabled && item.scheduledDate.isNotBlank()) {
                        "Content scheduled with reminder"
                    } else {
                        "Added to Content Planner"
                    }
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
            _isSaving.value = false
        }
    }

    fun updatePlannerItem(itemId: String, item: PlannerItem, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            plannerRepository.updateItem(itemId, item)
                .onSuccess {
                    ReminderScheduler.syncReminder(appContext, item.copy(id = itemId), remindersGloballyEnabled)
                    _toastMessage.value = "Content plan updated"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
            _isSaving.value = false
        }
    }

    fun advancePlannerStatus(item: PlannerItem) {
        val next = PlannerOptions.nextStatus(item.status)
        updatePlannerStatus(item, next)
    }

    fun updatePlannerStatus(item: PlannerItem, newStatus: String) {
        viewModelScope.launch {
            val isPublished = newStatus == "Published"
            plannerRepository.updateStatus(item.id, newStatus, disableReminder = isPublished)
                .onSuccess {
                    if (isPublished) {
                        ReminderScheduler.cancelReminder(appContext, item.id)
                    } else {
                        ReminderScheduler.syncReminder(
                            appContext,
                            item.copy(status = newStatus),
                            remindersGloballyEnabled
                        )
                    }
                    _toastMessage.value = "Status moved to $newStatus"
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun deletePlannerItem(itemId: String) {
        viewModelScope.launch {
            plannerRepository.deleteItem(itemId)
                .onSuccess {
                    ReminderScheduler.cancelReminder(appContext, itemId)
                    _toastMessage.value = "Removed from planner"
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun importQueuedIdea(idea: ContentIdea, scheduledDate: String = PlannerDateUtils.todayIso()) {
        viewModelScope.launch {
            _isSaving.value = true
            val plannerItem = PlannerItem(
                title = idea.title,
                description = idea.summary.ifBlank { idea.hook },
                platform = idea.platform,
                format = idea.contentFormat,
                status = "Idea",
                priority = "Medium",
                scheduledDate = scheduledDate,
                scheduledTime = "10:00",
                reminderEnabled = false,
                reminderMinutesBefore = 60L,
                sourceIdeaId = idea.id,
                checklistNotes = idea.plannerNote
            )
            plannerRepository.createItem(plannerItem)
                .onSuccess {
                    ideaRepository.setQueuedForPlanner(idea.id, queued = false, plannerNote = idea.plannerNote)
                    _toastMessage.value = "Scheduled queued idea"
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
            _isSaving.value = false
        }
    }

    fun createTask(task: CreatorTask, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            taskRepository.createTask(task)
                .onSuccess {
                    _toastMessage.value = "Task added"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
            _isSaving.value = false
        }
    }

    fun toggleTaskCompleted(task: CreatorTask) {
        viewModelScope.launch {
            taskRepository.toggleCompleted(task.id, !task.completed)
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
                .onSuccess { _toastMessage.value = "Task deleted" }
                .onFailure { _toastMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    private fun friendlyFirestoreMessage(error: Throwable): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied. Please sign in again with Google and retry."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Connection unavailable. Your changes will sync when back online."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your session expired. Please sign in with Google again."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Something went wrong. Please try again."
        }
    }
}
