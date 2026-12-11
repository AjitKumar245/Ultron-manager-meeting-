package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.UltronAiService
import com.example.data.firestore.UltronRepository
import com.example.data.firestore.unwrapFirestoreRootError
import com.example.data.model.AppLanguage
import com.example.data.model.ApprovalStatus
import com.example.data.model.ChatMessage
import com.example.data.model.CommChannel
import com.example.data.model.CommDraft
import com.example.data.model.ModuleTeachGuide
import com.example.data.model.ResearchDomain
import com.example.data.model.ResearchEntry
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UltronMeeting
import com.example.data.model.UltronTask
import com.example.data.model.UserProfile
import com.example.voice.UltronVoiceController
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
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface TeachState {
    data object Hidden : TeachState
    data class Loading(val moduleTitle: String) : TeachState
    data class Ready(val guide: ModuleTeachGuide) : TeachState
    data class Error(val moduleTitle: String, val message: String) : TeachState
}

class UltronViewModel(
    private val repository: UltronRepository,
    private val aiService: UltronAiService,
    val voiceController: UltronVoiceController,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private companion object {
        const val TAG = "UltronVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreRootError(error) ?: throw error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val tasksState: StateFlow<UiState<List<UltronTask>>> = repository.observeTasks(currentUserId)
        .map<List<UltronTask>, UiState<List<UltronTask>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreRootError(error) ?: throw error
            Log.w(TAG, "Error observing tasks", root)
            emit(UiState.Error(root.message ?: "Failed to load tasks"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val meetingsState: StateFlow<UiState<List<UltronMeeting>>> = repository.observeMeetings(currentUserId)
        .map<List<UltronMeeting>, UiState<List<UltronMeeting>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreRootError(error) ?: throw error
            Log.w(TAG, "Error observing meetings", root)
            emit(UiState.Error(root.message ?: "Failed to load meetings"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val researchState: StateFlow<UiState<List<ResearchEntry>>> = repository.observeResearch(currentUserId)
        .map<List<ResearchEntry>, UiState<List<ResearchEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreRootError(error) ?: throw error
            Log.w(TAG, "Error observing research", root)
            emit(UiState.Error(root.message ?: "Failed to load research"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val commsState: StateFlow<UiState<List<CommDraft>>> = repository.observeComms(currentUserId)
        .map<List<CommDraft>, UiState<List<CommDraft>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreRootError(error) ?: throw error
            Log.w(TAG, "Error observing communications", root)
            emit(UiState.Error(root.message ?: "Failed to load communication drafts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _briefingState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val briefingState: StateFlow<AiStreamState> = _briefingState.asStateFlow()

    private val _researchAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val researchAiState: StateFlow<AiStreamState> = _researchAiState.asStateFlow()

    private val _draftAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val draftAiState: StateFlow<AiStreamState> = _draftAiState.asStateFlow()

    private val _teachState = MutableStateFlow<TeachState>(TeachState.Hidden)
    val teachState: StateFlow<TeachState> = _teachState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatStreaming = MutableStateFlow(false)
    val chatStreaming: StateFlow<Boolean> = _chatStreaming.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private val _biometricUnlockedThisSession = MutableStateFlow(false)
    val biometricUnlockedThisSession: StateFlow<Boolean> = _biometricUnlockedThisSession.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
    }

    private fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName
        )

    fun currentLanguage(): AppLanguage = currentProfile().appLanguage()

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun markBiometricUnlocked() {
        _biometricUnlockedThisSession.value = true
    }

    fun localizedGreeting(profile: UserProfile?): String {
        val name = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        return when (profile?.appLanguage() ?: AppLanguage.EN) {
            AppLanguage.EN -> "Good morning, $name. Your ULTRON AI system is ready. What are your priorities and updates for today?"
            AppLanguage.HI -> "सुप्रभात, $name। आपका ULTRON AI सिस्टम तैयार है। आज के लिए आपकी प्राथमिकताएं और अपडेट क्या हैं?"
            AppLanguage.OR -> "ସୁପ୍ରଭାତ, $name। ଆପଣଙ୍କର ULTRON AI ସିଷ୍ଟମ୍ ପ୍ରସ୍ତୁତ ଅଛି। ଆଜି ପାଇଁ ଆପଣଙ୍କର ପ୍ରାଥମିକତା ଏବଂ ଅପଡେଟ୍ କ'ଣ?"
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val res = repository.updateUserPreferences(currentUserId, language = language)
            res.onSuccess {
                voiceController.updateSettings(language, currentProfile().voicePitch.toFloat())
            }.onFailure { err ->
                _actionFeedback.value = err.localizedMessage ?: "Could not update language."
            }
        }
    }

    fun updateDisplayName(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _actionFeedback.value = "Display name cannot be empty."
            return
        }
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, displayName = clean)
                .onSuccess { _actionFeedback.value = "Associate name updated." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun toggleBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, biometricLockEnabled = enabled)
                .onSuccess {
                    if (!enabled) _biometricUnlockedThisSession.value = true
                    _actionFeedback.value = if (enabled) "Biometric lock enabled." else "Biometric lock disabled."
                }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update security." }
        }
    }

    fun toggleVoiceAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, voiceAutoSpeak = enabled)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update voice preference." }
        }
    }

    fun updateVoicePitch(pitch: Double) {
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, voicePitch = pitch)
                .onSuccess {
                    voiceController.updateSettings(currentLanguage(), pitch.toFloat())
                }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update voice pitch." }
        }
    }

    fun addTask(title: String, category: TaskCategory, priority: TaskPriority, dueLabel: String) {
        val clean = title.trim()
        if (clean.isEmpty()) {
            _actionFeedback.value = "Please enter a task title."
            return
        }
        viewModelScope.launch {
            repository.addTask(currentUserId, clean, category, priority, dueLabel)
                .onSuccess { _actionFeedback.value = "Task added to Ultron Queue." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to add task." }
        }
    }

    fun toggleTask(task: UltronTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(currentUserId, task.id, !task.completed)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update task." }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, taskId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to remove task." }
        }
    }

    fun addMeeting(title: String, agenda: String, scheduledLabel: String, meetUrl: String, venue: String) {
        if (title.isBlank() || scheduledLabel.isBlank()) {
            _actionFeedback.value = "Meeting title and schedule are required."
            return
        }
        viewModelScope.launch {
            repository.addMeeting(currentUserId, title, agenda, scheduledLabel, meetUrl, venue)
                .onSuccess { _actionFeedback.value = "Google Meet session scheduled." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to schedule meeting." }
        }
    }

    fun saveMeetingNotes(meetingId: String, notes: String, complete: Boolean) {
        viewModelScope.launch {
            repository.updateMeetingNotesOrComplete(currentUserId, meetingId, notes, complete)
                .onSuccess {
                    _actionFeedback.value = if (complete) "Meeting marked completed." else "Meeting notes saved."
                }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update meeting." }
        }
    }

    fun deleteMeeting(meetingId: String) {
        viewModelScope.launch {
            repository.deleteMeeting(currentUserId, meetingId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete meeting." }
        }
    }

    fun addResearchEntry(title: String, domain: ResearchDomain, summary: String, nextStep: String) {
        if (title.isBlank()) {
            _actionFeedback.value = "Research title is required."
            return
        }
        viewModelScope.launch {
            repository.addResearch(currentUserId, title, domain, summary, nextStep)
                .onSuccess { _actionFeedback.value = "Saved to Research Vault." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save research." }
        }
    }

    fun toggleResearchPin(entry: ResearchEntry) {
        viewModelScope.launch {
            repository.toggleResearchPinned(currentUserId, entry.id, !entry.pinned)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update pin." }
        }
    }

    fun deleteResearch(researchId: String) {
        viewModelScope.launch {
            repository.deleteResearch(currentUserId, researchId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to remove research." }
        }
    }

    fun addCommDraft(channel: CommChannel, recipient: String, subject: String, body: String) {
        if (subject.isBlank() || body.isBlank()) {
            _actionFeedback.value = "Subject and draft body are required."
            return
        }
        viewModelScope.launch {
            repository.addCommDraft(currentUserId, channel, recipient, subject, body)
                .onSuccess { _actionFeedback.value = "Draft queued for your approval." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save draft." }
        }
    }

    fun updateCommApproval(draft: CommDraft, targetStatus: ApprovalStatus) {
        viewModelScope.launch {
            repository.updateCommApproval(currentUserId, draft.id, targetStatus)
                .onSuccess {
                    _actionFeedback.value = when (targetStatus) {
                        ApprovalStatus.APPROVED -> "Draft approved. Ready to dispatch."
                        ApprovalStatus.DISPATCHED -> "Marked as dispatched."
                        ApprovalStatus.PENDING_APPROVAL -> "Updated."
                    }
                }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Approval update failed." }
        }
    }

    fun deleteCommDraft(commId: String) {
        viewModelScope.launch {
            repository.deleteCommDraft(currentUserId, commId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete draft." }
        }
    }

    fun generateDailyBriefing() {
        val profile = currentProfile()
        val tasks = (tasksState.value as? UiState.Success)?.data.orEmpty()
        val meetings = (meetingsState.value as? UiState.Success)?.data.orEmpty()
        val research = (researchState.value as? UiState.Success)?.data.orEmpty()
        val comms = (commsState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _briefingState.value = AiStreamState.Loading
            try {
                var finalOutput = ""
                aiService.streamDailyBriefing(
                    tasks = tasks,
                    meetings = meetings,
                    research = research,
                    comms = comms,
                    language = profile.appLanguage(),
                    associateName = profile.displayName
                ).collect { text ->
                    finalOutput = text
                    _briefingState.value = AiStreamState.Streaming(text)
                }
                if (finalOutput.isNotBlank()) {
                    _briefingState.value = AiStreamState.Success(finalOutput)
                    repository.updateUserPreferences(currentUserId, dailyBriefing = finalOutput)
                    if (profile.voiceAutoSpeak) {
                        voiceController.speak(finalOutput, profile.appLanguage(), profile.voicePitch.toFloat())
                    }
                } else {
                    _briefingState.value = AiStreamState.Error("Daily briefing returned empty.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Briefing timed out", e)
                _briefingState.value = AiStreamState.Error("Briefing request timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Briefing failed", e)
                _briefingState.value = AiStreamState.Error(e.localizedMessage ?: "Unable to generate briefing.")
            }
        }
    }

    fun teachModule(moduleTitle: String, moduleContext: String) {
        val lang = currentLanguage()
        viewModelScope.launch {
            _teachState.value = TeachState.Loading(moduleTitle)
            try {
                val guide = aiService.generateModuleExplanation(moduleTitle, moduleContext, lang)
                _teachState.value = TeachState.Ready(guide)
                if (currentProfile().voiceAutoSpeak) {
                    voiceController.speak(guide.whatItDoes, lang, currentProfile().voicePitch.toFloat())
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Teach module timed out", e)
                _teachState.value = TeachState.Error(moduleTitle, "Teaching request timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teach module failed", e)
                _teachState.value = TeachState.Error(moduleTitle, e.localizedMessage ?: "Could not load explanation.")
            }
        }
    }

    fun dismissTeachSheet() {
        _teachState.value = TeachState.Hidden
    }

    fun analyzeResearch(topic: String, domain: ResearchDomain, mode: String, bitmap: Bitmap?) {
        if (topic.isBlank()) {
            _actionFeedback.value = "Enter a topic, theory, or product to analyze."
            return
        }
        val profile = currentProfile()
        viewModelScope.launch {
            _researchAiState.value = AiStreamState.Loading
            try {
                var finalOutput = ""
                aiService.streamResearchAnalysis(topic, domain, mode, profile.appLanguage(), bitmap)
                    .collect { text ->
                        finalOutput = text
                        _researchAiState.value = AiStreamState.Streaming(text)
                    }
                if (finalOutput.isNotBlank()) {
                    _researchAiState.value = AiStreamState.Success(finalOutput)
                } else {
                    _researchAiState.value = AiStreamState.Error("Analysis returned empty.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Research analysis timed out", e)
                _researchAiState.value = AiStreamState.Error("Analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Research analysis failed", e)
                _researchAiState.value = AiStreamState.Error(e.localizedMessage ?: "Analysis failed.")
            }
        }
    }

    fun generateCommDraft(channel: CommChannel, recipient: String, topic: String) {
        if (topic.isBlank()) {
            _actionFeedback.value = "Describe what you want Ultron AI to draft."
            return
        }
        viewModelScope.launch {
            _draftAiState.value = AiStreamState.Loading
            try {
                var finalOutput = ""
                aiService.streamCommDraft(channel, recipient, topic, currentLanguage())
                    .collect { text ->
                        finalOutput = text
                        _draftAiState.value = AiStreamState.Streaming(text)
                    }
                if (finalOutput.isNotBlank()) {
                    _draftAiState.value = AiStreamState.Success(finalOutput)
                } else {
                    _draftAiState.value = AiStreamState.Error("Draft returned empty.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft generation timed out", e)
                _draftAiState.value = AiStreamState.Error("Draft timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft generation failed", e)
                _draftAiState.value = AiStreamState.Error(e.localizedMessage ?: "Draft generation failed.")
            }
        }
    }

    fun clearDraftAiState() {
        _draftAiState.value = AiStreamState.Idle
    }

    fun sendChatMessage(message: String, bitmap: Bitmap? = null) {
        val clean = message.trim()
        if (clean.isEmpty() || _chatStreaming.value) return
        val profile = currentProfile()
        val historySnapshot = _chatMessages.value.map { it.isUser to it.text }
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = clean)
        val assistantId = UUID.randomUUID().toString()
        val placeholderMsg = ChatMessage(id = assistantId, isUser = false, text = "", isStreaming = true)

        _chatMessages.value = _chatMessages.value + userMsg + placeholderMsg
        _chatStreaming.value = true

        viewModelScope.launch {
            try {
                var finalReply = ""
                aiService.streamChatReply(
                    history = historySnapshot,
                    userMessage = clean,
                    language = profile.appLanguage(),
                    associateName = profile.displayName,
                    imageBitmap = bitmap
                ).collect { accumulated ->
                    finalReply = accumulated
                    _chatMessages.value = _chatMessages.value.map { item ->
                        if (item.id == assistantId) item.copy(text = accumulated, isStreaming = true) else item
                    }
                }
                _chatMessages.value = _chatMessages.value.map { item ->
                    if (item.id == assistantId) {
                        item.copy(
                            text = finalReply.ifBlank { "No response received." },
                            isStreaming = false
                        )
                    } else item
                }
                if (profile.voiceAutoSpeak && finalReply.isNotBlank()) {
                    voiceController.speak(finalReply, profile.appLanguage(), profile.voicePitch.toFloat())
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatMessages.value = _chatMessages.value.map { item ->
                    if (item.id == assistantId) {
                        item.copy(text = "Request timed out. Please retry.", isStreaming = false)
                    } else item
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatMessages.value = _chatMessages.value.map { item ->
                    if (item.id == assistantId) {
                        item.copy(text = "Error: ${e.localizedMessage ?: "Failed to respond."}", isStreaming = false)
                    } else item
                }
            } finally {
                _chatStreaming.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
