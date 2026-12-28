package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ActionTier
import com.example.core.AssistantLanguage
import com.example.core.AssistantState
import com.example.core.DashboardTab
import com.example.core.DiagnosticTestResult
import com.example.core.ExecutionMode
import com.example.core.OwnerVoiceSettings
import com.example.core.PermissionItem
import com.example.core.VerificationCaller
import com.example.core.VoiceVerificationResult
import com.example.data.FirestoreAuditLog
import com.example.data.FirestoreChatMessage
import com.example.data.FirestoreMemory
import com.example.data.FirestoreRepository
import com.example.data.FirestoreTask
import com.example.data.SettingsStore
import com.example.services.ActionRouter
import com.example.services.GeminiAiService
import com.example.services.PermissionsDiagnostics
import com.example.services.RoutedAction
import com.example.services.SpeechService
import com.example.services.VoiceLockService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "BeautyViewModel"

data class EnrollmentUiState(
    val currentStep: Int = 0,
    val isRecording: Boolean = false,
    val liveAudioLevel: Float = 0.08f,
    val capturedEmbeddings: List<List<Float>> = emptyList(),
    val ownerName: String = "Owner",
    val usedLiveMicAny: Boolean = false,
    val statusNote: String = ""
)

class BeautyViewModel(
    application: Application,
    private val userId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    firestore: FirebaseFirestore
) : ViewModel() {
    private val context = application.applicationContext
    private val repository = FirestoreRepository(firestore)
    private val settingsStore = SettingsStore(context)
    private val voiceLockService = VoiceLockService(context)
    private val speechService = SpeechService(context)
    private val geminiService = GeminiAiService()
    private val actionRouter = ActionRouter(context)
    private val diagnostics = PermissionsDiagnostics(context)

    val settings: StateFlow<OwnerVoiceSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OwnerVoiceSettings())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Real-time Firestore flows with two-tier CancellationException unwrapping
    val memories: StateFlow<List<FirestoreMemory>> = repository.observeMemories(userId)
        .catch { error -> handleStreamError("memories", error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<FirestoreTask>> = repository.observeTasks(userId)
        .catch { error -> handleStreamError("tasks", error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<FirestoreAuditLog>> = repository.observeAuditLogs(userId)
        .catch { error -> handleStreamError("audit logs", error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<FirestoreChatMessage>> = repository.observeMessages(userId)
        .catch { error -> handleStreamError("messages", error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun handleStreamError(label: String, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.e(TAG, "Failed observing $label", root)
        _statusBanner.value = "Sync error ($label): ${root.message ?: "Unable to connect to Firestore"}"
    }

    private val _assistantState = MutableStateFlow(AssistantState.IDLE)
    val assistantState: StateFlow<AssistantState> = _assistantState.asStateFlow()

    private val _activeTab = MutableStateFlow(DashboardTab.CHAT)
    val activeTab: StateFlow<DashboardTab> = _activeTab.asStateFlow()

    private val _audioLevel = MutableStateFlow(0.08f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _lastVoiceScore = MutableStateFlow<Int?>(null)
    val lastVoiceScore: StateFlow<Int?> = _lastVoiceScore.asStateFlow()

    private val _lastVerificationMessage = MutableStateFlow<String?>(null)
    val lastVerificationMessage: StateFlow<String?> = _lastVerificationMessage.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionItem>>(diagnostics.inspectPermissions())
    val permissions: StateFlow<List<PermissionItem>> = _permissions.asStateFlow()

    private val _testResults = MutableStateFlow<List<DiagnosticTestResult>>(emptyList())
    val testResults: StateFlow<List<DiagnosticTestResult>> = _testResults.asStateFlow()

    private val _isRunningTests = MutableStateFlow(false)
    val isRunningTests: StateFlow<Boolean> = _isRunningTests.asStateFlow()

    private val _enrollmentState = MutableStateFlow(
        EnrollmentUiState(ownerName = userDisplayName.ifBlank { "Owner" })
    )
    val enrollmentState: StateFlow<EnrollmentUiState> = _enrollmentState.asStateFlow()

    private val _showPinUnlockDialog = MutableStateFlow(false)
    val showPinUnlockDialog: StateFlow<Boolean> = _showPinUnlockDialog.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private var pendingCommandAfterUnlock: String? = null
    private var activePipelineJob: Job? = null

    init {
        viewModelScope.launch {
            repository.upsertUserProfile(userDisplayName.ifBlank { "Owner" }, userEmail)
        }
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                speechService.updateVoiceConfig(s.speechRate, s.speechPitch, s.speechVolume)
            }
        }
        speechService.onSpeakingChanged = { speaking ->
            if (!speaking && _assistantState.value == AssistantState.SPEAKING) {
                _assistantState.value = AssistantState.IDLE
                _audioLevel.value = 0.08f
                viewModelScope.launch {
                    val s = settings.first()
                    if (s.continuousVoiceEnabled && s.isEnrolled) {
                        delay(450L)
                        if (_assistantState.value == AssistantState.IDLE) startListening()
                    }
                }
            }
        }
        speechService.onPartialTranscript = { partial -> _liveTranscript.value = partial }
        speechService.onFinalTranscript = { finalText ->
            _liveTranscript.value = finalText
            submitCommand(finalText)
        }
        speechService.onRmsChanged = { rms -> _audioLevel.value = rms }
        speechService.onListenError = { msg ->
            _statusBanner.value = msg
            if (_assistantState.value == AssistantState.LISTENING) {
                _assistantState.value = AssistantState.IDLE
                _audioLevel.value = 0.08f
            }
        }
        startTimerTicker()
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val runningTimers = tasks.value.filter { it.type == "TIMER" && it.running && !it.done }
                for (timer in runningTimers) {
                    val next = (timer.remainingSeconds.toInt() - 1).coerceAtLeast(0)
                    val finished = next == 0
                    repository.updateTimerState(
                        id = timer.id,
                        remaining = next,
                        running = !finished,
                        done = finished
                    )
                    if (finished) {
                        val msg = "Timer complete: ${timer.title}"
                        _statusBanner.value = msg
                        speechService.speak(msg, settings.value.language)
                    }
                }
            }
        }
    }

    fun selectTab(tab: DashboardTab) {
        _activeTab.value = tab
        if (tab == DashboardTab.SYSTEM) refreshPermissions()
    }

    fun refreshPermissions() { _permissions.value = diagnostics.inspectPermissions() }
    fun dismissBanner() { _statusBanner.value = null }

    fun updateEnrollmentName(name: String) {
        _enrollmentState.value = _enrollmentState.value.copy(ownerName = name)
    }

    fun recordEnrollmentPhrase() {
        val state = _enrollmentState.value
        if (state.isRecording) return
        viewModelScope.launch {
            _enrollmentState.value = state.copy(isRecording = true, statusNote = "Listening for voiceprint...")
            val capture = voiceLockService.capturePhraseEmbedding(
                phraseIndex = state.currentStep,
                onLevel = { lvl -> _enrollmentState.value = _enrollmentState.value.copy(liveAudioLevel = lvl) }
            )
            val updated = state.capturedEmbeddings.toMutableList()
            if (state.currentStep < updated.size) updated[state.currentStep] = capture.embedding
            else updated.add(capture.embedding)
            val nextStep = minOf(2, updated.size)
            val note = if (capture.usedLiveMic) {
                "Captured live mic voiceprint (${updated.size}/3)."
            } else {
                "Captured local voiceprint profile (${updated.size}/3) — mic fallback safe."
            }
            _enrollmentState.value = _enrollmentState.value.copy(
                isRecording = false,
                liveAudioLevel = 0.08f,
                capturedEmbeddings = updated,
                currentStep = nextStep,
                usedLiveMicAny = state.usedLiveMicAny || capture.usedLiveMic,
                statusNote = note
            )
        }
    }

    fun completeEnrollment() {
        val state = _enrollmentState.value
        if (state.capturedEmbeddings.size < 3) return
        viewModelScope.launch {
            val merged = voiceLockService.mergeEmbeddings(state.capturedEmbeddings)
            val ownerName = state.ownerName.trim().ifBlank { userDisplayName.ifBlank { "Owner" } }
            settingsStore.saveEnrollment(ownerName, merged, state.capturedEmbeddings.size)
            repository.logAudit(
                command = "Owner Voice Enrollment",
                status = "VERIFIED",
                voiceScorePercent = 100,
                tier = "CORE",
                detail = if (state.usedLiveMicAny) "3 phrases enrolled via live AudioRecord" else "3 phrases enrolled via local fallback engine"
            )
            val greeting = when (settings.value.language) {
                AssistantLanguage.HINDI -> "नमस्ते $ownerName जी! आपकी आवाज़ सुरक्षित रूप से रजिस्टर हो गई है। अब बताइए, आज क्या मदद करूँ?"
                AssistantLanguage.HINGLISH -> "Namaste $ownerName ji! Aapki voice lock ho gayi hai. Ab bataiye, aaj Beauty aapki kya help kare?"
                AssistantLanguage.ENGLISH -> "Hello $ownerName! Your Owner Voice Lock is active. How can Beauty help you today?"
            }
            if (messages.value.isEmpty()) {
                repository.addMessage(sender = "BEAUTY", text = greeting, voiceScorePercent = 100)
            }
            _lastVoiceScore.value = 100
            _lastVerificationMessage.value = "Owner Enrolled"
            _enrollmentState.value = EnrollmentUiState(ownerName = ownerName)
            speakAndReturnIdle(greeting, settings.value.language)
        }
    }

    fun startReEnroll() {
        viewModelScope.launch {
            _enrollmentState.value = EnrollmentUiState(ownerName = settings.value.ownerName)
            settingsStore.resetEnrollment()
        }
    }

    fun startListening() {
        if (_assistantState.value == AssistantState.SPEAKING) {
            bargeIn(); return
        }
        _statusBanner.value = null
        _liveTranscript.value = ""
        _assistantState.value = AssistantState.LISTENING
        speechService.startListening(settings.value.language)
    }

    fun bargeIn() {
        activePipelineJob?.cancel()
        speechService.stopSpeaking()
        _statusBanner.value = "Barge-in active — listening..."
        _assistantState.value = AssistantState.LISTENING
        _audioLevel.value = 0.25f
        speechService.startListening(settings.value.language)
    }

    fun cancelActiveCommand() {
        activePipelineJob?.cancel()
        speechService.stopSpeaking()
        speechService.stopListening()
        _assistantState.value = AssistantState.IDLE
        _audioLevel.value = 0.08f
        _liveTranscript.value = ""
        _statusBanner.value = "Command cancelled."
        viewModelScope.launch {
            repository.logAudit("Cancel / Stop", "CANCELLED", _lastVoiceScore.value ?: 0, "CORE", "Instant user cancellation")
        }
    }

    fun submitCommand(rawInput: String, bypassWithManualAuth: Boolean = false) {
        val text = rawInput.trim()
        if (text.isBlank()) return
        activePipelineJob?.cancel()
        speechService.stopSpeaking()
        speechService.stopListening()
        _liveTranscript.value = ""

        activePipelineJob = viewModelScope.launch {
            val currentSettings = settings.value
            val routed = actionRouter.route(text)
            if (routed is RoutedAction.CancelCommand) {
                cancelActiveCommand()
                return@launch
            }

            // Mandatory Owner Voice Verification Gate
            val verifiedScore: Int
            if (bypassWithManualAuth) {
                verifiedScore = 100
                _lastVoiceScore.value = 100
                _lastVerificationMessage.value = "Manual Unlock"
            } else {
                _assistantState.value = AssistantState.VERIFYING_OWNER
                _lastVerificationMessage.value = "Verifying Owner..."
                when (val result = voiceLockService.verifySpeaker(currentSettings)) {
                    is VoiceVerificationResult.Verified -> {
                        verifiedScore = result.scorePercent
                        _lastVoiceScore.value = verifiedScore
                        _lastVerificationMessage.value = "Owner Verified"
                    }
                    is VoiceVerificationResult.Mismatch -> {
                        val score = result.scorePercent
                        _lastVoiceScore.value = score
                        _lastVerificationMessage.value = "Owner voice mismatch"
                        _assistantState.value = AssistantState.BLOCKED
                        val mismatchText = actionRouter.mismatchReply(currentSettings.language)
                        repository.addMessage(sender = "USER", text = text, voiceScorePercent = score)
                        repository.addMessage(
                            sender = "BEAUTY",
                            text = mismatchText,
                            tier = "LOCK",
                            actionStatus = "BLOCKED",
                            voiceScorePercent = score
                        )
                        repository.logAudit(
                            command = text,
                            status = "BLOCKED",
                            voiceScorePercent = score,
                            tier = "LOCK",
                            detail = "Owner voice mismatch ($score% < ${(currentSettings.sensitivityThreshold * 100).toInt()}%)"
                        )
                        pendingCommandAfterUnlock = if (currentSettings.pinFallbackEnabled) text else null
                        _statusBanner.value = if (currentSettings.pinFallbackEnabled) {
                            "Owner voice mismatch ($score%) — tap PIN to unlock or switch to Owner mode."
                        } else {
                            "Owner voice mismatch ($score%) — execution blocked."
                        }
                        speechService.speak(mismatchText, currentSettings.language)
                        delay(2200L)
                        if (_assistantState.value == AssistantState.BLOCKED) _assistantState.value = AssistantState.IDLE
                        return@launch
                    }
                }
            }

            repository.addMessage(sender = "USER", text = text, voiceScorePercent = verifiedScore)

            val tier = actionRouter.tierLabel(routed)
            when (routed) {
                is RoutedAction.SetTimer -> executeTimer(routed, verifiedScore, currentSettings.language)
                is RoutedAction.SetAlarm -> executeAlarm(routed, verifiedScore, currentSettings.language)
                is RoutedAction.AddReminder -> executeReminder(routed, verifiedScore, currentSettings.language)
                is RoutedAction.AddNote -> executeNote(routed, verifiedScore, currentSettings.language)
                is RoutedAction.AddMemory -> executeAddMemory(routed, verifiedScore, currentSettings.language)
                is RoutedAction.SearchMemory -> executeSearchMemory(routed, verifiedScore, currentSettings.language)
                is RoutedAction.DeleteMemory -> executeDeleteMemory(routed, verifiedScore, currentSettings.language)
                is RoutedAction.WebSearch -> executeWebSearch(routed, verifiedScore, currentSettings.language)
                is RoutedAction.LaunchApp -> executeLaunchApp(routed, verifiedScore, currentSettings.language)
                is RoutedAction.ShareText -> executeShareText(routed, verifiedScore, currentSettings.language)
                is RoutedAction.DraftMessage -> executeDraftMessage(routed, verifiedScore, currentSettings.executionMode, currentSettings.language)
                is RoutedAction.Tier3Call, RoutedAction.Tier3LockScreen, is RoutedAction.Tier3Automation ->
                    executeTier3Bridge(routed, text, verifiedScore, tier, currentSettings.language)
                RoutedAction.ConversationFallback -> runGeminiConversation(text, verifiedScore, currentSettings)
                RoutedAction.CancelCommand -> Unit
            }
        }
    }

    private suspend fun executeTimer(action: RoutedAction.SetTimer, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        repository.addTask("TIMER", action.label, "Countdown active", ActionRouter.formatDuration(action.seconds), action.seconds, true)
            .onFailure { _statusBanner.value = "Failed to save timer: ${it.message}" }
        val reply = when (language) {
            AssistantLanguage.HINDI -> "${ActionRouter.formatDuration(action.seconds)} का टाइमर शुरू कर दिया है।"
            AssistantLanguage.HINGLISH -> "Ji, ${ActionRouter.formatDuration(action.seconds)} ka timer start kar diya hai!"
            AssistantLanguage.ENGLISH -> "Timer set for ${ActionRouter.formatDuration(action.seconds)} and running now."
        }
        finishActionMessage("Set timer ${action.seconds}s", reply, ActionTier.TIER_1_DIRECT.badge, "TIMER", action.label, action.seconds.toString(), "COMPLETED", score, language)
    }

    private suspend fun executeAlarm(action: RoutedAction.SetAlarm, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        repository.addTask("ALARM", action.label, "Scheduled for ${action.timeLabel}", action.timeLabel)
        val reply = when (language) {
            AssistantLanguage.HINDI -> "${action.timeLabel} का अलार्म सेव कर दिया गया है।"
            AssistantLanguage.HINGLISH -> "Done! ${action.timeLabel} ka alarm save kar diya hai."
            AssistantLanguage.ENGLISH -> "Alarm saved for ${action.timeLabel} in your Tasks tab."
        }
        finishActionMessage("Set alarm ${action.timeLabel}", reply, ActionTier.TIER_1_DIRECT.badge, "ALARM", "${action.label} • ${action.timeLabel}", action.timeLabel, "COMPLETED", score, language)
    }

    private suspend fun executeReminder(action: RoutedAction.AddReminder, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        repository.addTask("REMINDER", action.title, "Added by voice command")
        val reply = when (language) {
            AssistantLanguage.HINDI -> "रिमाइंडर जोड़ दिया गया: ${action.title}"
            AssistantLanguage.HINGLISH -> "Bilkul! Reminder add ho gaya: ${action.title}"
            AssistantLanguage.ENGLISH -> "Reminder added: ${action.title}."
        }
        finishActionMessage("Remind: ${action.title}", reply, ActionTier.TIER_1_DIRECT.badge, "REMINDER", action.title, null, "COMPLETED", score, language)
    }

    private suspend fun executeNote(action: RoutedAction.AddNote, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        repository.addTask("NOTE", action.title, action.content)
        finishActionMessage("Note: ${action.title}", "Note saved: ${action.title}.", ActionTier.TIER_1_DIRECT.badge, "NOTE", action.title, action.content, "COMPLETED", score, language)
    }

    private suspend fun executeAddMemory(action: RoutedAction.AddMemory, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        repository.addMemory(action.title, action.content, action.category, action.tags)
        val reply = when (language) {
            AssistantLanguage.HINDI -> "याद रख लिया: ${action.content}"
            AssistantLanguage.HINGLISH -> "Samajh gayi! Cloud Memory mein save kar liya: ${action.content}"
            AssistantLanguage.ENGLISH -> "Got it! Synced to your Memory Graph: ${action.title}."
        }
        finishActionMessage("Remember: ${action.title}", reply, ActionTier.TIER_1_DIRECT.badge, "MEMORY", action.title, action.content, "COMPLETED", score, language)
    }

    private suspend fun executeSearchMemory(action: RoutedAction.SearchMemory, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val all = repository.getMemoriesSnapshot()
        val matches = if (action.query.isBlank()) all.take(4) else all.filter {
            it.title.contains(action.query, true) || it.content.contains(action.query, true) || it.tags.contains(action.query, true)
        }.take(4)
        val reply = if (matches.isEmpty()) "I don't have a saved memory matching '${action.query}' yet."
        else "Here's what I remember: " + matches.joinToString("; ") { "${it.title} (${it.content})" }
        finishActionMessage("Recall: ${action.query}", reply, ActionTier.TIER_1_DIRECT.badge, "MEMORY", "Memory Lookup (${matches.size})", action.query, "COMPLETED", score, language)
    }

    private suspend fun executeDeleteMemory(action: RoutedAction.DeleteMemory, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val target = repository.getMemoriesSnapshot().firstOrNull {
            it.title.contains(action.query, true) || it.content.contains(action.query, true)
        }
        val reply = if (target != null) {
            repository.deleteMemoryById(target.id)
            "Removed memory: ${target.title}."
        } else "No memory matched '${action.query}' to remove."
        finishActionMessage("Forget: ${action.query}", reply, ActionTier.TIER_1_DIRECT.badge, "MEMORY", "Memory Update", action.query, "COMPLETED", score, language)
    }

    private suspend fun executeWebSearch(action: RoutedAction.WebSearch, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val launched = actionRouter.launchWebSearchIntent(action.query)
        val reply = if (launched) "Opening web search for '${action.query}'." else "Prepared web search for '${action.query}'."
        finishActionMessage("Search: ${action.query}", reply, ActionTier.TIER_1_DIRECT.badge, "SEARCH", action.query, action.query, "COMPLETED", score, language)
    }

    private suspend fun executeLaunchApp(action: RoutedAction.LaunchApp, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val launched = actionRouter.launchAppByName(action.appName)
        val reply = if (launched) "Launching ${action.appName}!" else "${action.appName} isn't installed or resolvable directly on this device."
        finishActionMessage("Open ${action.appName}", reply, ActionTier.TIER_1_DIRECT.badge, "LAUNCH", action.appName, action.appName, if (launched) "COMPLETED" else "NEEDS_SETUP", score, language)
    }

    private suspend fun executeShareText(action: RoutedAction.ShareText, score: Int, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        actionRouter.launchShareIntent(action.text)
        finishActionMessage("Share text", "Opened Android share sheet for your text.", ActionTier.TIER_1_DIRECT.badge, "SHARE", "Share Sheet", action.text, "COMPLETED", score, language)
    }

    private suspend fun executeDraftMessage(routed: RoutedAction.DraftMessage, score: Int, mode: ExecutionMode, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val status = if (mode == ExecutionMode.AUTONOMOUS) "READY_AUTO" else "PENDING_APPROVAL"
        val reply = when (language) {
            AssistantLanguage.HINDI -> "${routed.recipient} के लिए ${routed.channel} ड्राफ्ट तैयार है। कृपया भेजने से पहले देखें।"
            AssistantLanguage.HINGLISH -> "${routed.recipient} ke liye ${routed.channel} draft ready hai — preview check karke send karein!"
            AssistantLanguage.ENGLISH -> "Drafted a ${routed.channel} reply for ${routed.recipient}. Review below to send."
        }
        repository.addMessage(
            sender = "BEAUTY",
            text = reply,
            tier = ActionTier.TIER_2_GUIDED.badge,
            actionType = if (routed.channel.equals("WhatsApp", true)) "DRAFT_WHATSAPP" else "DRAFT_SMS",
            actionTitle = "${routed.channel} Draft • ${routed.recipient}",
            actionRecipient = routed.recipient,
            actionPayload = routed.body,
            actionStatus = status,
            voiceScorePercent = score
        )
        repository.logAudit("Draft ${routed.channel} to ${routed.recipient}", "DRAFTED", score, ActionTier.TIER_2_GUIDED.badge, routed.body)
        if (mode == ExecutionMode.AUTONOMOUS) actionRouter.launchMessageDraftIntent(routed.channel, routed.recipient, routed.body)
        speakAndReturnIdle(reply, language)
    }

    private suspend fun executeTier3Bridge(routed: RoutedAction, rawText: String, score: Int, tier: ActionTier, language: AssistantLanguage) {
        _assistantState.value = AssistantState.EXECUTING
        val diag = actionRouter.executeBridgeAction(routed)
        val recipient = if (routed is RoutedAction.Tier3Call) routed.recipient else null
        repository.addMessage(
            sender = "BEAUTY",
            text = diag.diagnosticMessage,
            tier = tier.badge,
            actionType = if (routed is RoutedAction.Tier3Call) "CALL" else "BRIDGE",
            actionTitle = diag.title,
            actionRecipient = recipient,
            actionPayload = diag.recommendedModule,
            actionStatus = "REQUIRES_BRIDGE",
            voiceScorePercent = score
        )
        repository.logAudit(rawText, "BRIDGE_REQUIRED", score, tier.badge, diag.diagnosticMessage)
        speakAndReturnIdle("Requires native module or OS permission. Check the diagnostic card.", language)
    }

    private suspend fun runGeminiConversation(userMessage: String, score: Int, currentSettings: OwnerVoiceSettings) {
        _assistantState.value = AssistantState.THINKING
        val recentHistory = messages.value.takeLast(8).map { (it.sender == "USER") to it.text }
        val msgId = repository.addMessage(sender = "BEAUTY", text = "Thinking…", voiceScorePercent = score).getOrDefault("")
        try {
            val fullText = geminiService.streamReply(
                userMessage = userMessage,
                language = currentSettings.language,
                ownerName = currentSettings.ownerName,
                memories = memories.value,
                recentHistory = recentHistory,
                onDelta = { partial -> if (msgId.isNotBlank()) repository.updateMessageText(msgId, partial) }
            )
            val finalReply = fullText.trim().ifBlank { "I didn't receive a response. Please try again." }
            if (msgId.isNotBlank()) repository.updateMessageText(msgId, finalReply)
            repository.logAudit(userMessage, "EXECUTED", score, "GEMINI", "Firebase AI Logic reply (${finalReply.length} chars)")
            speakAndReturnIdle(finalReply, currentSettings.language)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini timed out", e)
            val err = "Gemini request timed out. Please check connectivity and try again."
            if (msgId.isNotBlank()) repository.updateMessageText(msgId, err)
            _statusBanner.value = err
            _assistantState.value = AssistantState.IDLE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini failed", e)
            val err = e.localizedMessage ?: "Unable to reach Gemini right now."
            if (msgId.isNotBlank()) repository.updateMessageText(msgId, "AI Service Error: $err")
            repository.logAudit(userMessage, "BRIDGE_REQUIRED", score, "GEMINI", err)
            _statusBanner.value = err
            _assistantState.value = AssistantState.IDLE
        }
    }

    private suspend fun finishActionMessage(
        rawCommand: String,
        reply: String,
        tier: String,
        actionType: String,
        actionTitle: String,
        actionPayload: String?,
        actionStatus: String,
        score: Int,
        language: AssistantLanguage
    ) {
        repository.addMessage(
            sender = "BEAUTY",
            text = reply,
            tier = tier,
            actionType = actionType,
            actionTitle = actionTitle,
            actionPayload = actionPayload,
            actionStatus = actionStatus,
            voiceScorePercent = score
        )
        repository.logAudit(rawCommand, "EXECUTED", score, tier, actionTitle)
        speakAndReturnIdle(reply, language)
    }

    private suspend fun speakAndReturnIdle(text: String, language: AssistantLanguage) {
        _assistantState.value = AssistantState.SPEAKING
        speechService.speak(text, language)
        delay(2200L)
        if (_assistantState.value == AssistantState.SPEAKING) _assistantState.value = AssistantState.IDLE
    }

    fun approveDraft(messageId: String, channel: String, recipient: String, body: String) {
        viewModelScope.launch {
            val ok = actionRouter.launchMessageDraftIntent(channel, recipient, body)
            repository.updateMessageAction(messageId, if (ok) "COMPLETED" else "CANCELLED", body)
            repository.logAudit("Approve $channel draft to $recipient", "EXECUTED", _lastVoiceScore.value ?: 100, ActionTier.TIER_2_GUIDED.badge, body)
            _statusBanner.value = if (ok) "Opened $channel composer." else "Unable to launch $channel."
        }
    }

    fun cancelDraft(messageId: String) {
        viewModelScope.launch { repository.updateMessageAction(messageId, "CANCELLED", null) }
    }

    fun openDialer(recipient: String) { actionRouter.launchDialerIntent(recipient) }
    fun openSystemTimer(seconds: Int, label: String) { actionRouter.launchSystemTimerIntent(seconds, label) }

    fun addMemory(title: String, content: String, category: String, tags: String) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(title, content, category, tags)
                .onSuccess { _statusBanner.value = "Memory synced to Firestore." }
                .onFailure { _statusBanner.value = "Failed to save memory: ${it.message}" }
        }
    }

    fun updateMemory(memory: FirestoreMemory) {
        viewModelScope.launch {
            repository.updateMemory(memory)
                .onFailure { _statusBanner.value = "Failed to update memory: ${it.message}" }
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            repository.deleteMemoryById(id)
                .onFailure { _statusBanner.value = "Failed to delete memory: ${it.message}" }
        }
    }

    fun toggleTaskDone(task: FirestoreTask) {
        viewModelScope.launch {
            repository.setTaskDone(task.id, !task.done)
                .onFailure { _statusBanner.value = "Failed to update task: ${it.message}" }
        }
    }

    fun toggleTimerRunning(task: FirestoreTask) {
        viewModelScope.launch {
            val reset = if (task.remainingSeconds <= 0L) task.durationSeconds.toInt() else task.remainingSeconds.toInt()
            repository.updateTimerState(task.id, reset, !task.running, false)
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            repository.deleteTaskById(id)
                .onFailure { _statusBanner.value = "Failed to delete task: ${it.message}" }
        }
    }

    fun addManualTask(type: String, title: String, detail: String, targetLabel: String) {
        viewModelScope.launch {
            val duration = if (type == "TIMER") 60 else 0
            repository.addTask(type, title, detail, if (type == "TIMER") "01:00" else targetLabel, duration, type == "TIMER")
                .onFailure { _statusBanner.value = "Failed to create task: ${it.message}" }
        }
    }

    fun clearLogs() {
        viewModelScope.launch { repository.clearAuditLogs() }
    }

    fun openPermissionSettings(item: PermissionItem) { diagnostics.openSettingsFor(item) }

    fun runCapabilityDiagnostics() {
        if (_isRunningTests.value) return
        viewModelScope.launch {
            _isRunningTests.value = true
            _testResults.value = emptyList()
            _testResults.value = diagnostics.runCapabilityTests()
            _isRunningTests.value = false
            refreshPermissions()
        }
    }

    fun setSensitivity(value: Float) { viewModelScope.launch { settingsStore.setSensitivity(value) } }
    fun setLanguage(language: AssistantLanguage) {
        speechService.applyLanguage(language)
        viewModelScope.launch { settingsStore.setLanguage(language) }
    }

    fun toggleExecutionMode() {
        viewModelScope.launch {
            val next = if (settings.value.executionMode == ExecutionMode.CONFIRM_FIRST) ExecutionMode.AUTONOMOUS else ExecutionMode.CONFIRM_FIRST
            settingsStore.setExecutionMode(next)
        }
    }

    fun setSimulatedCaller(caller: VerificationCaller) { viewModelScope.launch { settingsStore.setSimulatedCaller(caller) } }
    fun setPinFallbackEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setPinFallbackEnabled(enabled) } }
    fun updatePin(pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            settingsStore.updatePin(pin)
            _statusBanner.value = "Fallback PIN updated."
        }
    }

    fun setBiometricFallbackEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setBiometricFallbackEnabled(enabled) } }
    fun setContinuousVoiceEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setContinuousVoiceEnabled(enabled) } }

    fun setSpeechRate(value: Float) {
        val current = settings.value
        speechService.updateVoiceConfig(value, current.speechPitch, current.speechVolume)
        viewModelScope.launch { settingsStore.setSpeechRate(value) }
    }

    fun setSpeechPitch(value: Float) {
        val current = settings.value
        speechService.updateVoiceConfig(current.speechRate, value, current.speechVolume)
        viewModelScope.launch { settingsStore.setSpeechPitch(value) }
    }

    fun setSpeechVolume(value: Float) {
        val current = settings.value
        speechService.updateVoiceConfig(current.speechRate, current.speechPitch, value)
        viewModelScope.launch { settingsStore.setSpeechVolume(value) }
    }

    fun testVoice() {
        val current = settings.value
        speechService.updateVoiceConfig(current.speechRate, current.speechPitch, current.speechVolume)
        speechService.ensureAudibleMediaVolume()
        val sample = when (current.language) {
            AssistantLanguage.HINDI -> "नमस्ते! अब मेरी आवाज़ तेज़ और साफ़ आ रही है ना? बताइए, क्या मदद करूँ?"
            AssistantLanguage.HINGLISH -> "Namaste! Ab meri awaaz tez aur clear aa rahi hai na? Bataiye, kya help karun?"
            AssistantLanguage.ENGLISH -> "Hey there! My voice is faster, brighter, and louder now. How can I help you?"
        }
        _statusBanner.value = "Testing voice (${"%.2f".format(current.speechRate)}x speed, ${(current.speechVolume * 100).toInt()}% vol)"
        viewModelScope.launch {
            speakAndReturnIdle(sample, current.language)
        }
    }

    fun openPinUnlockDialog() { _pinError.value = null; _showPinUnlockDialog.value = true }
    fun dismissPinUnlockDialog() { _showPinUnlockDialog.value = false; _pinError.value = null }

    fun verifyPinAndUnlock(pin: String) {
        if (SettingsStore.hashPin(pin) == settings.value.pinHash) {
            _showPinUnlockDialog.value = false
            _pinError.value = null
            _statusBanner.value = "PIN verified — Owner unlocked."
            val pending = pendingCommandAfterUnlock
            pendingCommandAfterUnlock = null
            if (!pending.isNullOrBlank()) submitCommand(pending, bypassWithManualAuth = true)
        } else {
            _pinError.value = "Incorrect PIN (demo default: ${SettingsStore.DEFAULT_DEMO_PIN})"
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechService.release()
    }
}
