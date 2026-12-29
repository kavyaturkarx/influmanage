package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.AppPreferencesState
import com.example.core.common.UiState
import com.example.core.design.ThemeMode
import com.example.data.models.CreatorProfile
import com.example.data.repositories.CreatorProfileDataSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val userId: String,
    private val profileRepository: CreatorProfileDataSource,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    val profileState: StateFlow<UiState<CreatorProfile?>> = profileRepository.observeProfile(userId)
        .map<CreatorProfile?, UiState<CreatorProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load creator profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<AppPreferencesState> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppPreferencesState()
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionSuccess = MutableStateFlow<String?>(null)
    val actionSuccess: StateFlow<String?> = _actionSuccess.asStateFlow()

    fun clearFeedback() {
        _actionError.value = null
        _actionSuccess.value = null
    }

    fun completeOnboarding(profile: CreatorProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            _actionError.value = null
            val result = profileRepository.createProfile(profile)
            _isSaving.value = false
            result.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not save your profile."
            }
        }
    }

    fun updateProfile(profile: CreatorProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            _actionError.value = null
            val result = profileRepository.updateProfile(profile)
            _isSaving.value = false
            result.onSuccess {
                _actionSuccess.value = "Profile updated."
                onSuccess()
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not update profile."
            }
        }
    }

    fun updateGoals(
        monthlyContentGoal: Long,
        monthlyFollowerGoal: Long,
        primaryObjective: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _actionError.value = null
            val result = profileRepository.updateGoals(
                monthlyContentGoal = monthlyContentGoal,
                monthlyFollowerGoal = monthlyFollowerGoal,
                primaryObjective = primaryObjective
            )
            _isSaving.value = false
            result.onSuccess {
                _actionSuccess.value = "Monthly goals saved."
                onSuccess()
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not save goals."
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch {
            preferencesRepository.setCurrencyCode(code)
            val currentProfile = (profileState.value as? UiState.Success)?.data
            if (currentProfile != null) {
                profileRepository.updateCurrency(code).onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Currency updated locally only."
                }
            }
        }
    }

    fun setNotificationPreference(
        goalReminders: Boolean? = null,
        contentReminders: Boolean? = null,
        dealReminders: Boolean? = null,
        weeklySummary: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setNotificationPreference(
                goalReminders = goalReminders,
                contentReminders = contentReminders,
                dealReminders = dealReminders,
                weeklySummary = weeklySummary
            )
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = profileRepository.deleteProfile()
            _isSaving.value = false
            result.onSuccess {
                onDeleted()
            }.onFailure { error ->
                onError(error.localizedMessage ?: "Could not delete profile data.")
            }
        }
    }
}
