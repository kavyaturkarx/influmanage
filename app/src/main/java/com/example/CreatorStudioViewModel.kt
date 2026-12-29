package com.example

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEditAction
import com.example.ai.GeneratedIdeaPayload
import com.example.ai.IdeaRequest
import com.example.ai.InflumanageAiService
import com.example.ai.ScriptRequest
import com.example.core.common.UiState
import com.example.data.models.BrainMessage
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.StudioOptions
import com.example.data.repositories.ConversationDataSource
import com.example.data.repositories.IdeaDataSource
import com.example.data.repositories.ScriptDataSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CreatorStudioVM"

sealed interface IdeaGenerationState {
    data object Idle : IdeaGenerationState
    data object Loading : IdeaGenerationState
    data class Success(val idea: GeneratedIdeaPayload, val request: IdeaRequest) : IdeaGenerationState
    data class Error(val message: String) : IdeaGenerationState
}

sealed interface StreamingTextState {
    data object Idle : StreamingTextState
    data object Loading : StreamingTextState
    data class Streaming(val text: String) : StreamingTextState
    data class Success(val text: String) : StreamingTextState
    data class Error(val message: String) : StreamingTextState
}

class CreatorStudioViewModel(
    userId: String,
    private val ideaRepository: IdeaDataSource,
    private val scriptRepository: ScriptDataSource,
    private val conversationRepository: ConversationDataSource,
    private val isGuest: Boolean = false,
    private val guestAiUsageLimit: Int = com.example.core.common.DEFAULT_GUEST_AI_LIMIT,
    private val guestAiUsageCountProvider: () -> Int = { 0 },
    private val onIncrementGuestAiUsage: suspend () -> Unit = {},
    private val aiService: InflumanageAiService = InflumanageAiService()
) : ViewModel() {

    val ideasState: StateFlow<UiState<List<ContentIdea>>> = ideaRepository.observeIdeas(userId)
        .map<List<ContentIdea>, UiState<List<ContentIdea>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load saved ideas."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val scriptsState: StateFlow<UiState<List<CreatorScript>>> = scriptRepository.observeScripts(userId)
        .map<List<CreatorScript>, UiState<List<CreatorScript>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load scripts."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<BrainMessage>>> = conversationRepository.observeMessages(userId)
        .map<List<BrainMessage>, UiState<List<BrainMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load conversation."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _ideaGenState = MutableStateFlow<IdeaGenerationState>(IdeaGenerationState.Idle)
    val ideaGenState: StateFlow<IdeaGenerationState> = _ideaGenState.asStateFlow()

    private val _scriptGenState = MutableStateFlow<StreamingTextState>(StreamingTextState.Idle)
    val scriptGenState: StateFlow<StreamingTextState> = _scriptGenState.asStateFlow()

    private val _scriptEditAiState = MutableStateFlow<StreamingTextState>(StreamingTextState.Idle)
    val scriptEditAiState: StateFlow<StreamingTextState> = _scriptEditAiState.asStateFlow()

    private val _brainStreamingState = MutableStateFlow<StreamingTextState>(StreamingTextState.Idle)
    val brainStreamingState: StateFlow<StreamingTextState> = _brainStreamingState.asStateFlow()

    private val _activeEditAction = MutableStateFlow<AiEditAction?>(null)
    val activeEditAction: StateFlow<AiEditAction?> = _activeEditAction.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _guestAiLimitReached = MutableStateFlow(false)
    val guestAiLimitReached: StateFlow<Boolean> = _guestAiLimitReached.asStateFlow()

    fun dismissGuestAiLimit() {
        _guestAiLimitReached.value = false
    }

    private fun checkGuestAiAllowed(): Boolean {
        if (!isGuest) return true
        if (guestAiUsageCountProvider() >= guestAiUsageLimit) {
            _guestAiLimitReached.value = true
            return false
        }
        return true
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    // --- AI IDEA STUDIO ---

    fun generateIdea(request: IdeaRequest) {
        if (request.topic.isBlank()) {
            _ideaGenState.value = IdeaGenerationState.Error("Please enter a topic before generating an idea.")
            return
        }
        if (!checkGuestAiAllowed()) return
        viewModelScope.launch {
            _ideaGenState.value = IdeaGenerationState.Loading
            try {
                val payload = aiService.generateIdea(request)
                if (isGuest) onIncrementGuestAiUsage()
                _ideaGenState.value = IdeaGenerationState.Success(payload, request)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Idea generation timed out", e)
                _ideaGenState.value = IdeaGenerationState.Error("Idea generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Idea generation failed", e)
                _ideaGenState.value = IdeaGenerationState.Error(
                    e.localizedMessage ?: "Failed to generate idea. Check your connection and try again."
                )
            }
        }
    }

    fun resetIdeaGeneration() {
        _ideaGenState.value = IdeaGenerationState.Idle
    }

    fun saveGeneratedIdea(
        payload: GeneratedIdeaPayload,
        request: IdeaRequest,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val idea = ContentIdea(
                title = payload.title,
                summary = payload.summary,
                targetAudience = payload.targetAudience.ifBlank { request.targetAudience },
                hook = payload.hook,
                contentFormat = payload.contentFormat.ifBlank { request.contentFormat },
                platform = request.platform,
                category = request.niche,
                language = request.language,
                tone = request.tone,
                objective = request.objective,
                valueProposition = payload.valueProposition,
                thumbnailConcept = payload.thumbnailConcept,
                suggestedDuration = payload.suggestedDuration,
                suggestedCta = payload.suggestedCta,
                contentStructure = payload.contentStructure,
                favorite = false,
                queuedForPlanner = false,
                plannerNote = ""
            )
            ideaRepository.saveIdea(idea)
                .onSuccess { id ->
                    _toastMessage.value = "Idea saved to library."
                    onSaved(id)
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to save idea."
                }
        }
    }

    fun updateIdea(ideaId: String, updated: ContentIdea, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ideaRepository.updateIdea(ideaId, updated)
                .onSuccess {
                    _toastMessage.value = "Idea updated."
                    onSuccess()
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to update idea."
                }
        }
    }

    fun toggleIdeaFavorite(ideaId: String, current: Boolean) {
        viewModelScope.launch {
            ideaRepository.toggleFavorite(ideaId, !current)
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not update favorite." }
        }
    }

    fun toggleIdeaPlannerQueue(idea: ContentIdea) {
        viewModelScope.launch {
            val nextQueued = !idea.queuedForPlanner
            val note = if (nextQueued && idea.plannerNote.isBlank()) {
                "Queued for Content Planner (${idea.platform})"
            } else idea.plannerNote
            ideaRepository.setQueuedForPlanner(idea.id, nextQueued, note)
                .onSuccess {
                    _toastMessage.value = if (nextQueued) "Queued for Content Planner." else "Removed from planner queue."
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Could not update planner status."
                }
        }
    }

    fun deleteIdea(ideaId: String) {
        viewModelScope.launch {
            ideaRepository.deleteIdea(ideaId)
                .onSuccess { _toastMessage.value = "Idea deleted." }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to delete idea." }
        }
    }

    fun convertIdeaToScript(idea: ContentIdea, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val outline = if (idea.contentStructure.isNotEmpty()) {
                idea.contentStructure.mapIndexed { idx, beat -> "${idx + 1}. $beat" }.joinToString("\n")
            } else ""
            val content = buildString {
                append("## Opening Hook\n${idea.hook.ifBlank { "[Write your opening hook here]" }}\n\n")
                append("## Introduction\n${idea.summary}\n\n")
                append("## Main Content\n")
                if (outline.isNotEmpty()) append("$outline\n\n") else append("[Expand your core talking points]\n\n")
                append("## Key Takeaways\n${idea.valueProposition}\n\n")
                append("## Call to Action\n${idea.suggestedCta.ifBlank { "[Add your CTA here]" }}")
            }
            val folder = when {
                idea.platform.contains("YouTube", true) && idea.contentFormat.contains("Short", true) -> "Shorts"
                idea.platform.contains("YouTube", true) -> "YouTube"
                idea.platform.contains("Instagram", true) -> "Reels"
                idea.contentFormat.contains("Podcast", true) -> "Podcast"
                idea.contentFormat.contains("Brand", true) -> "Sponsored"
                else -> "General"
            }
            val script = CreatorScript(
                title = idea.title,
                topic = idea.title,
                platform = idea.platform,
                format = idea.contentFormat,
                language = idea.language,
                duration = idea.suggestedDuration.ifBlank { "5 - 8 minutes" },
                targetAudience = idea.targetAudience,
                tone = idea.tone,
                storytellingStyle = "Problem to solution",
                objective = idea.objective,
                folder = folder,
                content = content,
                wordCount = StudioOptions.countWords(content),
                estimatedSeconds = StudioOptions.estimateSpeakingSeconds(StudioOptions.countWords(content)),
                favorite = false,
                revisionCount = 1L,
                lastEditedSummary = "Converted from saved idea",
                sourceIdeaId = idea.id
            )
            scriptRepository.createScript(script)
                .onSuccess { id ->
                    _toastMessage.value = "Script draft created from idea."
                    onCreated(id)
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to create script."
                }
        }
    }

    // --- SCRIPT STUDIO ---

    fun createBlankScript(
        title: String,
        platform: String,
        format: String,
        folder: String,
        language: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val starter = "## Opening Hook\n\n## Introduction\n\n## Main Content\n\n## Call to Action\n"
            val script = CreatorScript(
                title = title.trim().ifEmpty { "Untitled Script" },
                topic = title.trim(),
                platform = platform,
                format = format,
                language = language,
                folder = folder,
                content = starter,
                wordCount = StudioOptions.countWords(starter),
                estimatedSeconds = StudioOptions.estimateSpeakingSeconds(StudioOptions.countWords(starter)),
                lastEditedSummary = "Blank draft created"
            )
            scriptRepository.createScript(script)
                .onSuccess { onCreated(it) }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to create script." }
        }
    }

    fun generateAndCreateScript(
        request: ScriptRequest,
        title: String,
        folder: String,
        onCreated: (String) -> Unit
    ) {
        if (request.topic.isBlank()) {
            _scriptGenState.value = StreamingTextState.Error("Please enter a topic for your script.")
            return
        }
        if (!checkGuestAiAllowed()) return
        viewModelScope.launch {
            _scriptGenState.value = StreamingTextState.Loading
            try {
                val generatedText = aiService.generateScriptStream(request) { accumulated ->
                    _scriptGenState.value = StreamingTextState.Streaming(accumulated)
                }
                if (isGuest) onIncrementGuestAiUsage()
                _scriptGenState.value = StreamingTextState.Success(generatedText)
                val finalTitle = title.trim().ifEmpty { request.topic.trim().take(120) }
                val words = StudioOptions.countWords(generatedText)
                val script = CreatorScript(
                    title = finalTitle,
                    topic = request.topic.trim(),
                    platform = request.platform,
                    format = request.format,
                    language = request.language,
                    duration = request.duration,
                    targetAudience = request.targetAudience,
                    tone = request.tone,
                    storytellingStyle = request.storytellingStyle,
                    objective = request.objective,
                    folder = folder,
                    content = generatedText,
                    wordCount = words,
                    estimatedSeconds = StudioOptions.estimateSpeakingSeconds(words),
                    revisionCount = 1L,
                    lastEditedSummary = "Generated with Gemini"
                )
                scriptRepository.createScript(script)
                    .onSuccess { id ->
                        _toastMessage.value = "Script generated and saved."
                        _scriptGenState.value = StreamingTextState.Idle
                        onCreated(id)
                    }
                    .onFailure { err ->
                        _scriptGenState.value = StreamingTextState.Error(
                            err.localizedMessage ?: "Generated script could not be saved."
                        )
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out", e)
                _scriptGenState.value = StreamingTextState.Error("Script generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptGenState.value = StreamingTextState.Error(
                    e.localizedMessage ?: "Failed to generate script."
                )
            }
        }
    }

    fun resetScriptGeneration() {
        _scriptGenState.value = StreamingTextState.Idle
    }

    suspend fun saveScriptSuspend(scriptId: String, script: CreatorScript): Result<Unit> =
        scriptRepository.updateScript(scriptId, script)

    fun saveScript(scriptId: String, script: CreatorScript, silent: Boolean = false) {
        viewModelScope.launch {
            scriptRepository.updateScript(scriptId, script)
                .onSuccess {
                    if (!silent) _toastMessage.value = "Script saved."
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to save script."
                }
        }
    }

    fun toggleScriptFavorite(scriptId: String, current: Boolean) {
        viewModelScope.launch {
            scriptRepository.toggleFavorite(scriptId, !current)
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not update favorite." }
        }
    }

    fun duplicateScript(script: CreatorScript, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            scriptRepository.duplicateScript(script)
                .onSuccess { id ->
                    _toastMessage.value = "Script duplicated."
                    onDuplicated(id)
                }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to duplicate script." }
        }
    }

    fun deleteScript(scriptId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            scriptRepository.deleteScript(scriptId)
                .onSuccess {
                    _toastMessage.value = "Script deleted."
                    onDeleted()
                }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to delete script." }
        }
    }

    fun runScriptEditAction(
        currentContent: String,
        action: AiEditAction,
        platform: String,
        language: String
    ) {
        if (currentContent.isBlank()) {
            _scriptEditAiState.value = StreamingTextState.Error("Write or generate some script text first.")
            _activeEditAction.value = action
            return
        }
        if (!checkGuestAiAllowed()) return
        viewModelScope.launch {
            _activeEditAction.value = action
            _scriptEditAiState.value = StreamingTextState.Loading
            try {
                val output = aiService.applyScriptEditStream(
                    currentScript = currentContent,
                    action = action,
                    platform = platform,
                    language = language
                ) { accumulated ->
                    _scriptEditAiState.value = StreamingTextState.Streaming(accumulated)
                }
                if (isGuest) onIncrementGuestAiUsage()
                _scriptEditAiState.value = StreamingTextState.Success(output)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script AI edit timed out", e)
                _scriptEditAiState.value = StreamingTextState.Error("AI edit timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script AI edit failed", e)
                _scriptEditAiState.value = StreamingTextState.Error(
                    e.localizedMessage ?: "Failed to run AI edit."
                )
            }
        }
    }

    fun dismissScriptEditPreview() {
        _activeEditAction.value = null
        _scriptEditAiState.value = StreamingTextState.Idle
    }

    // --- CREATOR BRAIN ---

    fun sendBrainMessage(text: String, profile: CreatorProfile?) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (!checkGuestAiAllowed()) return

        val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val ideas = (ideasState.value as? UiState.Success)?.data.orEmpty()
        val scripts = (scriptsState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _brainStreamingState.value = StreamingTextState.Loading
            val saveUserResult = conversationRepository.addMessage("user", trimmed)
            if (saveUserResult.isFailure) {
                _brainStreamingState.value = StreamingTextState.Error(
                    saveUserResult.exceptionOrNull()?.localizedMessage ?: "Failed to send message."
                )
                return@launch
            }
            try {
                val reply = aiService.streamCreatorBrainReply(
                    profile = profile,
                    savedIdeaCount = ideas.size,
                    savedScriptCount = scripts.size,
                    recentIdeaTitles = ideas.take(5).map { it.title },
                    recentScriptTitles = scripts.take(5).map { it.title },
                    history = currentMessages,
                    userMessage = trimmed
                ) { accumulated ->
                    _brainStreamingState.value = StreamingTextState.Streaming(accumulated)
                }
                if (isGuest) onIncrementGuestAiUsage()
                conversationRepository.addMessage("model", reply)
                    .onFailure { err ->
                        _toastMessage.value = err.localizedMessage ?: "Reply could not be saved."
                    }
                _brainStreamingState.value = StreamingTextState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Creator Brain timed out", e)
                _brainStreamingState.value = StreamingTextState.Error("Creator Brain timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Creator Brain failed", e)
                _brainStreamingState.value = StreamingTextState.Error(
                    e.localizedMessage ?: "Creator Brain request failed."
                )
            }
        }
    }

    fun dismissBrainError() {
        _brainStreamingState.value = StreamingTextState.Idle
    }

    fun toggleMessageSaved(message: BrainMessage) {
        viewModelScope.launch {
            conversationRepository.toggleSaved(message.id, !message.saved)
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not bookmark reply." }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            conversationRepository.deleteMessage(messageId)
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not delete message." }
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            conversationRepository.clearConversation()
                .onSuccess { _toastMessage.value = "Conversation cleared." }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to clear conversation." }
        }
    }

    fun convertMessageToIdea(message: BrainMessage, profile: CreatorProfile?) {
        viewModelScope.launch {
            val firstLine = message.text.lineSequence().firstOrNull { it.isNotBlank() }
                ?.replace(Regex("^[#*\\-\\d. ]+"), "")
                ?.trim()
                ?.take(120)
                ?: "Creator Brain Idea"
            val idea = ContentIdea(
                title = firstLine.ifEmpty { "Creator Brain Idea" },
                summary = message.text.take(1200),
                targetAudience = profile?.followerRange ?: "",
                hook = "",
                contentFormat = if (profile?.mainPlatform == "Instagram") "Instagram Reels" else "YouTube long-form",
                platform = profile?.mainPlatform ?: "YouTube",
                category = profile?.niche ?: "Other",
                language = profile?.preferredLanguage ?: "English",
                tone = "Engaging & clear",
                objective = profile?.primaryObjective ?: "Grow Audience",
                valueProposition = "Captured from Creator Brain",
                thumbnailConcept = "",
                suggestedDuration = "",
                suggestedCta = "",
                contentStructure = emptyList()
            )
            ideaRepository.saveIdea(idea)
                .onSuccess { _toastMessage.value = "Saved as an idea in AI Idea Studio." }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to save idea." }
        }
    }

    fun convertMessageToScript(
        message: BrainMessage,
        profile: CreatorProfile?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val firstLine = message.text.lineSequence().firstOrNull { it.isNotBlank() }
                ?.replace(Regex("^[#*\\-\\d. ]+"), "")
                ?.trim()
                ?.take(120)
                ?: "Creator Brain Draft"
            val content = message.text.take(30_000)
            val words = StudioOptions.countWords(content)
            val script = CreatorScript(
                title = firstLine.ifEmpty { "Creator Brain Draft" },
                topic = firstLine,
                platform = profile?.mainPlatform ?: "YouTube",
                format = if (profile?.mainPlatform == "Instagram") "Instagram Reels" else "YouTube long-form",
                language = profile?.preferredLanguage ?: "English",
                folder = "General",
                content = content,
                wordCount = words,
                estimatedSeconds = StudioOptions.estimateSpeakingSeconds(words),
                lastEditedSummary = "Converted from Creator Brain"
            )
            scriptRepository.createScript(script)
                .onSuccess { id ->
                    _toastMessage.value = "Saved as a script draft."
                    onCreated(id)
                }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Failed to convert to script." }
        }
    }
}
