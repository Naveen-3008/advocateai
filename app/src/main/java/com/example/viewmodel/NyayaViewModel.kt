package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.EmergencyAlertInfo
import com.example.ai.IndianLegalRagEngine
import com.example.ai.NyayaAiService
import com.example.data.NyayaFirestoreRepository
import com.example.data.UserPreferencesRepository
import com.example.firebase.friendlyFirestoreMessage
import com.example.model.AiPerformanceSummary
import com.example.model.BookmarkType
import com.example.model.CaseIntelligenceReport
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.CourtLevel
import com.example.model.DocumentAnalysisResult
import com.example.model.DocumentKind
import com.example.model.GroundedSource
import com.example.model.IpcBnsComparisonResult
import com.example.model.JudgmentItem
import com.example.model.JudgmentResearchResult
import com.example.model.LegalBookmark
import com.example.model.LegalDocumentRecord
import com.example.model.LegalDraftResult
import com.example.model.LegalMatter
import com.example.model.LegalReminder
import com.example.model.MatterStatus
import com.example.model.NyayaLanguage
import com.example.model.ReminderSource
import com.example.model.ResponseMode
import com.example.model.SectionCandidate
import com.example.model.SectionIdentificationResult
import com.example.model.SourceVerificationStatus
import com.example.model.TrackedCase
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.ThemePreference
import com.example.util.ParsedLegalDocument
import com.google.firebase.Firebase
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.content
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "NyayaViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
class NyayaViewModel(
    private val firestoreRepo: NyayaFirestoreRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val aiService: NyayaAiService,
    val currentUserId: String
) : ViewModel() {

    val themePreference: StateFlow<ThemePreference> = prefsRepo.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ThemePreference.LIGHT)

    val selectedLanguage: StateFlow<NyayaLanguage> = prefsRepo.preferredLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NyayaLanguage.EN)

    val responseMode: StateFlow<ResponseMode> = prefsRepo.responseMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ResponseMode.QUICK_ANSWER)

    val performanceSummary: StateFlow<AiPerformanceSummary> = aiService.performanceSummary

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId).toUiStateFlow("Failed to load profile")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        firestoreRepo.observeConversations(currentUserId).toUiStateFlow("Failed to load conversations")

    val mattersState: StateFlow<UiState<List<LegalMatter>>> =
        firestoreRepo.observeMatters(currentUserId).toUiStateFlow("Failed to load legal matters")

    val trackedCasesState: StateFlow<UiState<List<TrackedCase>>> =
        firestoreRepo.observeTrackedCases(currentUserId).toUiStateFlow("Failed to load tracked cases")

    val documentsState: StateFlow<UiState<List<LegalDocumentRecord>>> =
        firestoreRepo.observeDocuments(currentUserId).toUiStateFlow("Failed to load saved documents")

    val remindersState: StateFlow<UiState<List<LegalReminder>>> =
        firestoreRepo.observeReminders(currentUserId).toUiStateFlow("Failed to load reminders")

    val bookmarksState: StateFlow<UiState<List<LegalBookmark>>> =
        firestoreRepo.observeBookmarks(currentUserId).toUiStateFlow("Failed to load bookmarks")

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                firestoreRepo.observeMessages(currentUserId, convId).mapToUiState("Failed to load messages")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _chatStageLabel = MutableStateFlow("")
    val chatStageLabel: StateFlow<String> = _chatStageLabel.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _failedChatDraft = MutableStateFlow<String?>(null)
    val failedChatDraft: StateFlow<String?> = _failedChatDraft.asStateFlow()

    private val _pendingChatAttachments = MutableStateFlow<List<ParsedLegalDocument>>(emptyList())
    val pendingChatAttachments: StateFlow<List<ParsedLegalDocument>> = _pendingChatAttachments.asStateFlow()

    private val _latestChatGroundedSources = MutableStateFlow<List<GroundedSource>>(emptyList())
    val latestChatGroundedSources: StateFlow<List<GroundedSource>> = _latestChatGroundedSources.asStateFlow()

    private val _latestChatVerificationStatus = MutableStateFlow<SourceVerificationStatus?>(null)
    val latestChatVerificationStatus: StateFlow<SourceVerificationStatus?> = _latestChatVerificationStatus.asStateFlow()

    private val _latestChatResponseMode = MutableStateFlow<ResponseMode?>(null)
    val latestChatResponseMode: StateFlow<ResponseMode?> = _latestChatResponseMode.asStateFlow()

    private val _activeEmergencyAlert = MutableStateFlow<EmergencyAlertInfo?>(null)
    val activeEmergencyAlert: StateFlow<EmergencyAlertInfo?> = _activeEmergencyAlert.asStateFlow()

    // Specialized legal engine states
    private val _researchStageLabel = MutableStateFlow("")
    val researchStageLabel: StateFlow<String> = _researchStageLabel.asStateFlow()

    private val _sectionState = MutableStateFlow<UiState<SectionIdentificationResult>>(UiState.Idle)
    val sectionState: StateFlow<UiState<SectionIdentificationResult>> = _sectionState.asStateFlow()

    private val _ipcBnsState = MutableStateFlow<UiState<IpcBnsComparisonResult>>(UiState.Idle)
    val ipcBnsState: StateFlow<UiState<IpcBnsComparisonResult>> = _ipcBnsState.asStateFlow()

    private val _judgmentState = MutableStateFlow<UiState<JudgmentResearchResult>>(UiState.Idle)
    val judgmentState: StateFlow<UiState<JudgmentResearchResult>> = _judgmentState.asStateFlow()

    private val _docAnalysisState = MutableStateFlow<UiState<DocumentAnalysisResult>>(UiState.Idle)
    val docAnalysisState: StateFlow<UiState<DocumentAnalysisResult>> = _docAnalysisState.asStateFlow()

    private val _draftState = MutableStateFlow<UiState<LegalDraftResult>>(UiState.Idle)
    val draftState: StateFlow<UiState<LegalDraftResult>> = _draftState.asStateFlow()

    private val _caseIntelState = MutableStateFlow<UiState<CaseIntelligenceReport>>(UiState.Idle)
    val caseIntelState: StateFlow<UiState<CaseIntelligenceReport>> = _caseIntelState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var activeChatJob: Job? = null
    private var sectionJob: Job? = null
    private var ipcBnsJob: Job? = null
    private var judgmentJob: Job? = null
    private var docAnalysisJob: Job? = null
    private var draftJob: Job? = null
    private var caseIntelJob: Job? = null

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                firestoreRepo.ensureUserProfile(
                    displayName = user.displayName ?: "NYAYA Citizen",
                    email = user.email,
                    defaultLanguage = selectedLanguage.value
                )
            }
        }
    }

    fun showBannerMessage(message: String) {
        if (message.isNotBlank()) {
            _statusBanner.value = message
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            prefsRepo.setThemePreference(theme)
        }
    }

    fun setLanguage(language: NyayaLanguage) {
        viewModelScope.launch {
            prefsRepo.setPreferredLanguage(language)
            firestoreRepo.updateUserProfilePreferences(preferredLanguage = language)
        }
    }

    fun setResponseMode(mode: ResponseMode) {
        viewModelScope.launch {
            prefsRepo.setResponseMode(mode)
        }
    }

    fun updateProfileSettings(
        jurisdictionState: String,
        hearingReminders: Boolean,
        caseStatusAlerts: Boolean
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.updateUserProfilePreferences(
                jurisdictionState = jurisdictionState,
                hearingRemindersEnabled = hearingReminders,
                caseStatusAlertsEnabled = caseStatusAlerts
            )
            _statusBanner.value = if (res.isSuccess) {
                "Preferences saved."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception("Update failed"))
            }
        }
    }

    // --- CONVERSATIONAL AI ADVOCATE ---

    fun startNewConversation() {
        activeChatJob?.cancel()
        _isChatStreaming.value = false
        _activeConversationId.value = null
        _streamingText.value = ""
        _chatStageLabel.value = ""
        _chatError.value = null
        _failedChatDraft.value = null
        _pendingChatAttachments.value = emptyList()
        _latestChatGroundedSources.value = emptyList()
        _latestChatVerificationStatus.value = null
        _latestChatResponseMode.value = null
        _activeEmergencyAlert.value = null
    }

    fun selectConversation(conversationId: String) {
        activeChatJob?.cancel()
        _isChatStreaming.value = false
        _activeConversationId.value = conversationId
        _streamingText.value = ""
        _chatStageLabel.value = ""
        _chatError.value = null
        _failedChatDraft.value = null
        _latestChatGroundedSources.value = emptyList()
        _latestChatVerificationStatus.value = null
        _latestChatResponseMode.value = null
    }

    fun setChatAttachments(docs: List<ParsedLegalDocument>) {
        _pendingChatAttachments.value = docs.take(4)
    }

    fun addChatAttachments(docs: List<ParsedLegalDocument>) {
        if (docs.isEmpty()) return
        val combined = (_pendingChatAttachments.value + docs).take(4)
        _pendingChatAttachments.value = combined
    }

    fun removeChatAttachment(index: Int) {
        val current = _pendingChatAttachments.value
        if (index in current.indices) {
            _pendingChatAttachments.value = current.toMutableList().apply { removeAt(index) }
        }
    }

    fun clearChatAttachments() {
        _pendingChatAttachments.value = emptyList()
    }

    fun stopChatGeneration() {
        if (!_isChatStreaming.value) return
        val partial = _streamingText.value.trim()
        val convId = _activeConversationId.value
        val currentMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val language = selectedLanguage.value

        activeChatJob?.cancel()
        _isChatStreaming.value = false
        _chatStageLabel.value = ""

        if (partial.isNotBlank() && !convId.isNullOrBlank()) {
            viewModelScope.launch {
                val note = "$partial\n\n[Generation stopped by user]"
                firestoreRepo.appendMessageAndUpdateConversation(
                    conversationId = convId,
                    role = "model",
                    text = note,
                    language = language,
                    newMessageCount = (currentMessages.size + 1).toLong()
                )
                _streamingText.value = ""
            }
        } else {
            _streamingText.value = ""
        }
    }

    fun regenerateLastResponse() {
        if (_isChatStreaming.value || activeChatJob?.isActive == true) return
        val messages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val lastUserIdx = messages.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val lastUserMsg = messages[lastUserIdx]
        sendChatInternal(
            rawPrompt = lastUserMsg.text,
            appendUserMessage = false,
            historyCutIndex = lastUserIdx
        )
    }

    fun retryFailedChatPrompt() {
        val draft = _failedChatDraft.value ?: return
        _failedChatDraft.value = null
        val messages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val lastMsg = messages.lastOrNull()
        val alreadySavedUserTurn = lastMsg != null &&
            lastMsg.role == "user" &&
            lastMsg.text.trim().startsWith(draft.trim())
        sendChatInternal(
            rawPrompt = draft,
            appendUserMessage = !alreadySavedUserTurn,
            historyCutIndex = if (alreadySavedUserTurn) messages.lastIndex else null
        )
    }

    fun sendChatMessage(rawPrompt: String) {
        sendChatInternal(rawPrompt = rawPrompt, appendUserMessage = true)
    }

    private fun sendChatInternal(
        rawPrompt: String,
        appendUserMessage: Boolean,
        historyCutIndex: Int? = null
    ) {
        val trimmed = rawPrompt.trim()
        val attachments = _pendingChatAttachments.value
        if (trimmed.isBlank() && attachments.isEmpty()) return
        if (_isChatStreaming.value || activeChatJob?.isActive == true) return

        val prompt = trimmed.ifBlank {
            if (attachments.size == 1) {
                "Please analyze and explain the attached legal image/document (${attachments.first().fileName}) in simple language."
            } else {
                "Please analyze and explain the ${attachments.size} attached legal images/documents in simple language."
            }
        }

        _chatError.value = null
        _failedChatDraft.value = null
        _isChatStreaming.value = true
        _streamingText.value = ""
        _chatStageLabel.value = "Understanding your question..."
        _activeEmergencyAlert.value = IndianLegalRagEngine.detectEmergencyContext(prompt)

        val currentMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val priorMessages = if (historyCutIndex != null) {
            currentMessages.take(historyCutIndex.coerceIn(0, currentMessages.size))
        } else {
            currentMessages
        }
        val existingConversation = (_activeConversationId.value)?.let { id ->
            (conversationsState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }
        val historyForAi: List<Content> = priorMessages.takeLast(6).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }
        val language = selectedLanguage.value
        val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"

        activeChatJob = viewModelScope.launch {
            try {
                var convId = _activeConversationId.value
                var msgCount = currentMessages.size.toLong()
                if (convId == null) {
                    val created = firestoreRepo.createConversation(
                        title = prompt.take(70),
                        topic = inferTopic(prompt),
                        language = language,
                        firstMessagePreview = prompt
                    )
                    if (created.isFailure) {
                        _failedChatDraft.value = prompt
                        _chatError.value = friendlyFirestoreMessage(
                            created.exceptionOrNull() ?: Exception("Unable to start conversation")
                        )
                        _isChatStreaming.value = false
                        _chatStageLabel.value = ""
                        return@launch
                    }
                    convId = created.getOrThrow()
                    _activeConversationId.value = convId
                    msgCount = 0L
                }

                if (appendUserMessage) {
                    val userStoredText = if (attachments.isNotEmpty()) {
                        val names = attachments.joinToString(", ") { it.fileName }
                        "$prompt\n[Attached: $names]"
                    } else prompt

                    msgCount += 1
                    firestoreRepo.appendMessageAndUpdateConversation(
                        conversationId = convId,
                        role = "user",
                        text = userStoredText,
                        language = language,
                        newMessageCount = msgCount
                    )
                }

                val attachedBmps: List<Bitmap> = attachments
                    .flatMap { it.pageBitmaps }
                    .take(4)
                val attachedText: String? = attachments
                    .mapNotNull { doc ->
                        doc.extractedText?.takeIf { it.isNotBlank() }?.let { "--- ${doc.fileName} ---\n$it" }
                    }
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n\n")
                _pendingChatAttachments.value = emptyList()
                val activeMode = responseMode.value

                val result = aiService.sendChatTurnStreaming(
                    history = historyForAi,
                    conversationSummary = existingConversation?.summary,
                    userPrompt = prompt,
                    attachedImages = attachedBmps,
                    attachedDocText = attachedText,
                    language = language,
                    jurisdiction = jurisdiction,
                    responseMode = activeMode,
                    onStageChanged = { stage -> _chatStageLabel.value = stage },
                    onPartialText = { partial -> _streamingText.value = partial }
                )

                _latestChatGroundedSources.value = result.groundedSources
                _latestChatVerificationStatus.value = result.verificationStatus
                _latestChatResponseMode.value = result.responseModeUsed

                msgCount += 1
                firestoreRepo.appendMessageAndUpdateConversation(
                    conversationId = convId,
                    role = "model",
                    text = result.fullText,
                    language = language,
                    newMessageCount = msgCount
                )
                _streamingText.value = ""
                _chatStageLabel.value = ""

                // Compact older history silently in background when conversation grows beyond 6 turns
                val updatedHistoryPairs = priorMessages.map { it.role to it.text } +
                    listOf("user" to prompt, "model" to result.fullText)
                if (updatedHistoryPairs.size >= 8 && updatedHistoryPairs.size % 4 == 0) {
                    val resolvedConvId = convId
                    val olderChunk = updatedHistoryPairs.dropLast(4).takeLast(6)
                    launch {
                        val compacted = aiService.summarizeConversation(
                            existingSummary = existingConversation?.summary,
                            messagesToCompact = olderChunk
                        )
                        if (!compacted.isNullOrBlank()) {
                            firestoreRepo.updateConversationSummary(resolvedConvId, compacted)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _failedChatDraft.value = prompt
                _chatError.value = "The AI legal assistant timed out. Your message is saved—tap Retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _failedChatDraft.value = prompt
                _chatError.value = friendlyAiError(e)
            } finally {
                _isChatStreaming.value = false
                _chatStageLabel.value = ""
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteConversation(conversationId)
            if (res.isSuccess && _activeConversationId.value == conversationId) {
                startNewConversation()
            } else if (res.isFailure) {
                _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun saveConversationAsMatter(title: String, summaryText: String) {
        viewModelScope.launch {
            val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
            val matter = LegalMatter(
                title = title.ifBlank { "Saved AI Consultation" }.take(200),
                category = inferTopic(title),
                jurisdiction = jurisdiction,
                status = MatterStatus.OPEN.name,
                description = summaryText.take(7800),
                timelineEntries = listOf("${todayString()} | Consultation saved from Ask NYAYA"),
                evidenceChecklist = listOf(
                    "[ ] Written complaint / notice copy",
                    "[ ] Payment receipts / bank statements",
                    "[ ] Messages, emails, or call logs"
                )
            )
            val res = firestoreRepo.createMatter(matter)
            _statusBanner.value = if (res.isSuccess) {
                "Saved to My Legal Matters."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    // --- SPECIALIZED LEGAL ENGINES ---

    fun findSections(incident: String, dateNote: String) {
        if (incident.isBlank()) return
        sectionJob?.cancel()
        val lang = selectedLanguage.value
        val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
        sectionJob = viewModelScope.launch {
            _sectionState.value = UiState.Loading
            _researchStageLabel.value = "Checking applicable laws..."
            try {
                val result = aiService.findApplicableSections(
                    incidentDescription = incident.trim(),
                    incidentDateNote = dateNote.ifBlank { "Unspecified / Recent (post-July 2024)" },
                    jurisdiction = jurisdiction,
                    language = lang,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _sectionState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _sectionState.value = UiState.Error("Section analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Section identification failed", e)
                _sectionState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun compareIpcToBns(query: String) {
        if (query.isBlank()) return
        ipcBnsJob?.cancel()
        val lang = selectedLanguage.value
        ipcBnsJob = viewModelScope.launch {
            _ipcBnsState.value = UiState.Loading
            _researchStageLabel.value = "Checking applicable laws..."
            try {
                val result = aiService.compareIpcToBns(
                    query = query.trim(),
                    language = lang,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _ipcBnsState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _ipcBnsState.value = UiState.Error("Comparison timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "IPC-BNS comparison failed", e)
                _ipcBnsState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun researchJudgments(query: String, courtFilter: String) {
        if (query.isBlank()) return
        judgmentJob?.cancel()
        val lang = selectedLanguage.value
        judgmentJob = viewModelScope.launch {
            _judgmentState.value = UiState.Loading
            _researchStageLabel.value = "Verifying legal references..."
            try {
                val result = aiService.researchJudgments(
                    query = query.trim(),
                    courtFilter = courtFilter,
                    language = lang,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _judgmentState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _judgmentState.value = UiState.Error("Judgment research timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Judgment research failed", e)
                _judgmentState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun analyzeUploadedDocument(
        parsedDoc: ParsedLegalDocument?,
        pastedText: String,
        hint: String
    ) {
        val textToUse = pastedText.trim().ifBlank { parsedDoc?.extractedText.orEmpty() }
        val bitmaps = parsedDoc?.pageBitmaps.orEmpty()
        if (textToUse.isBlank() && bitmaps.isEmpty()) {
            _docAnalysisState.value = UiState.Error("Please upload a file (PDF, DOCX, TXT, Image) or paste document text.")
            return
        }
        docAnalysisJob?.cancel()
        val lang = selectedLanguage.value
        val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
        docAnalysisJob = viewModelScope.launch {
            _docAnalysisState.value = UiState.Loading
            _researchStageLabel.value = "Checking applicable laws..."
            try {
                val result = aiService.analyzeDocument(
                    documentText = textToUse.ifBlank { null },
                    documentBitmaps = bitmaps,
                    documentHint = hint.ifBlank { parsedDoc?.fileName ?: "Legal Document" },
                    language = lang,
                    jurisdiction = jurisdiction,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _docAnalysisState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _docAnalysisState.value = UiState.Error("Document analysis timed out. Try uploading fewer pages or clearer text.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _docAnalysisState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun saveDocumentAnalysis(result: DocumentAnalysisResult, sourceName: String?, rawText: String) {
        viewModelScope.launch {
            val record = LegalDocumentRecord(
                title = "${result.documentType}: ${result.caseOrReferenceDetails}".take(200),
                kind = DocumentKind.ANALYSIS.name,
                documentType = result.documentType.take(100),
                sourceFileName = sourceName?.take(255),
                extractedOrDraftText = rawText.ifBlank { result.simpleSummary }.take(28000),
                summary = buildString {
                    appendLine(result.simpleSummary)
                    if (result.allegationsVsFindingsNote.isNotBlank()) {
                        appendLine("\nAllegations vs Findings: ${result.allegationsVsFindingsNote}")
                    }
                }.take(7800),
                identifiedSections = result.recordedSections.joinToString("\n").take(3800),
                risksAndDeadlines = (result.keyDatesAndDeadlines + result.risksAndMissingInfo)
                    .joinToString("\n").take(3800),
                questionsForAdvocate = result.questionsForAdvocate.joinToString("\n").take(3800),
                draftVerifiedDisclaimer = true
            )
            val res = firestoreRepo.saveDocumentRecord(record)
            _statusBanner.value = if (res.isSuccess) {
                "Document analysis saved to My Matters."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun generateLegalDraft(docType: String, facts: String, jurisdiction: String) {
        if (facts.isBlank()) return
        draftJob?.cancel()
        val lang = selectedLanguage.value
        draftJob = viewModelScope.launch {
            _draftState.value = UiState.Loading
            _researchStageLabel.value = "Preparing your answer..."
            try {
                val result = aiService.generateLegalDraft(
                    documentType = docType,
                    purposeAndFacts = facts.trim(),
                    jurisdiction = jurisdiction.ifBlank { "Tamil Nadu, India" },
                    language = lang,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _draftState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _draftState.value = UiState.Error("Draft generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft generation failed", e)
                _draftState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun saveLegalDraft(title: String, docType: String, editedDraftText: String) {
        viewModelScope.launch {
            val record = LegalDocumentRecord(
                title = title.ifBlank { "$docType Draft" }.take(200),
                kind = DocumentKind.DRAFT.name,
                documentType = docType.take(100),
                extractedOrDraftText = editedDraftText.take(28000),
                summary = "AI-generated legal draft. Review with a qualified advocate before sending or filing.",
                draftVerifiedDisclaimer = true
            )
            val res = firestoreRepo.saveDocumentRecord(record)
            _statusBanner.value = if (res.isSuccess) {
                "Draft saved to My Matters."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun updateSavedDraft(docId: String, title: String, draftText: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateDraftText(docId, title, draftText)
            _statusBanner.value = if (res.isSuccess) "Draft updated." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun analyzeCaseIntelligence(disputeFacts: String) {
        if (disputeFacts.isBlank()) return
        caseIntelJob?.cancel()
        val lang = selectedLanguage.value
        val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
        caseIntelJob = viewModelScope.launch {
            _caseIntelState.value = UiState.Loading
            _researchStageLabel.value = "Checking applicable laws..."
            try {
                val report = aiService.analyzeCaseIntelligence(
                    disputeFacts = disputeFacts.trim(),
                    jurisdiction = jurisdiction,
                    language = lang,
                    onStageChanged = { _researchStageLabel.value = it }
                )
                _caseIntelState.value = UiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                _caseIntelState.value = UiState.Error("Case analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Case intelligence failed", e)
                _caseIntelState.value = UiState.Error(friendlyAiError(e))
            } finally {
                _researchStageLabel.value = ""
            }
        }
    }

    fun saveCaseReportAsMatter(report: CaseIntelligenceReport, originalFacts: String) {
        viewModelScope.launch {
            val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
            val seededChecklist = report.missingEvidence
                .map { "[ ] ${it.trim()}" }
                .ifEmpty { listOf("[ ] Agreement / receipt proof", "[ ] Written notices or chat screenshots") }
            val matter = LegalMatter(
                title = report.matterTitle.take(200),
                category = report.category.take(80),
                jurisdiction = jurisdiction,
                status = MatterStatus.OPEN.name,
                description = "${report.natureOfDispute}\n\nFacts: $originalFacts".take(7800),
                parties = report.partiesInvolved.take(950),
                applicableLaws = report.applicableFramework.take(3800),
                strengths = report.strengths.joinToString("\n• ", prefix = "• ").take(3800),
                weaknesses = (report.weaknesses + report.missingEvidence.map { "Missing evidence: $it" })
                    .joinToString("\n• ", prefix = "• ").take(3800),
                nextSteps = report.nextSteps.joinToString("\n• ", prefix = "• ").take(3800),
                timelineEntries = (report.timelineSummary + "${todayString()} | Case report saved to NYAYA AI")
                    .take(30),
                evidenceChecklist = seededChecklist.take(40)
            )
            val res = firestoreRepo.createMatter(matter)
            _statusBanner.value = if (res.isSuccess) {
                "Case intelligence & evidence checklist saved to My Matters."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    // --- MATTERS, TRACKED CASES, REMINDERS & BOOKMARKS CRUD ---

    fun createManualMatter(
        title: String,
        category: String,
        description: String,
        parties: String,
        evidenceItems: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val jurisdiction = (userProfileState.value as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"
            val checklist = evidenceItems
                .filter { it.isNotBlank() }
                .map { if (it.startsWith("[")) it else "[ ] ${it.trim()}" }
            val res = firestoreRepo.createMatter(
                LegalMatter(
                    title = title,
                    category = category,
                    jurisdiction = jurisdiction,
                    status = MatterStatus.OPEN.name,
                    description = description,
                    parties = parties.ifBlank { null },
                    timelineEntries = listOf("${todayString()} | Matter created"),
                    evidenceChecklist = checklist
                )
            )
            _statusBanner.value = if (res.isSuccess) "Matter added." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun updateMatterProgress(
        matter: LegalMatter,
        newStatus: MatterStatus,
        notes: String,
        newTimelineEvent: String?,
        updatedChecklist: List<String>? = null
    ) {
        viewModelScope.launch {
            val updatedTimeline = if (!newTimelineEvent.isNullOrBlank()) {
                (matter.timelineEntries + "${todayString()} | ${newTimelineEvent.trim()}").takeLast(30)
            } else {
                matter.timelineEntries
            }
            val res = firestoreRepo.updateMatter(
                matterId = matter.id,
                status = newStatus,
                personalNotes = notes,
                timelineEntries = updatedTimeline,
                evidenceChecklist = updatedChecklist ?: matter.evidenceChecklist
            )
            _statusBanner.value = if (res.isSuccess) "Matter updated." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun deleteMatter(matterId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteMatter(matterId)
            if (res.isFailure) _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
        }
    }

    fun addTrackedCase(
        cnrNumber: String,
        caseNumber: String,
        caseTitle: String,
        courtName: String,
        courtLevel: CourtLevel,
        petitioner: String,
        respondent: String,
        nextHearingDate: String,
        currentStatus: String,
        availableOrdersSummary: String = ""
    ) {
        viewModelScope.launch {
            val cnrClean = cnrNumber.trim().uppercase().takeIf { it.isNotEmpty() }
            val verifiedStamp = todayTimeString()
            val initialLog = "${todayString()} | Added to My Tracked Cases | Status: ${currentStatus.ifBlank { "Pending" }}"
            val tracked = TrackedCase(
                cnrNumber = cnrClean,
                caseNumber = caseNumber.ifBlank { cnrClean ?: "Manual Entry" },
                caseTitle = caseTitle,
                courtName = courtName,
                courtLevel = courtLevel.name,
                petitioner = petitioner.ifBlank { null },
                respondent = respondent.ifBlank { null },
                nextHearingDate = nextHearingDate.ifBlank { null },
                currentStatus = currentStatus.ifBlank { "Pending" },
                officialSourceUrl = courtLevel.portalUrl,
                verificationNote = "User verified via ${courtLevel.label} official portal",
                lastVerifiedAtText = verifiedStamp,
                availableOrdersSummary = availableOrdersSummary.trim().ifBlank { null },
                timelineLogs = listOf(initialLog)
            )
            val res = firestoreRepo.createTrackedCase(tracked)
            if (res.isSuccess && nextHearingDate.isNotBlank()) {
                firestoreRepo.createReminder(
                    LegalReminder(
                        title = "Hearing: ${caseTitle.take(120)}",
                        notes = "Court: $courtName | Case: ${tracked.caseNumber}",
                        dueDateText = nextHearingDate.trim().take(40),
                        sourceType = ReminderSource.CASE_UPDATE.name,
                        linkedCaseId = res.getOrNull(),
                        completed = false
                    )
                )
            }
            _statusBanner.value = if (res.isSuccess) {
                "Court case added to My Tracked Cases."
            } else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun updateTrackedCaseVerification(
        trackedCase: TrackedCase,
        newHearingDate: String,
        newStatus: String,
        newStage: String,
        newOrdersSummary: String = ""
    ) {
        viewModelScope.launch {
            val verifiedStamp = todayTimeString()
            val cleanHearing = newHearingDate.trim()
            val cleanStatus = newStatus.trim().ifBlank { trackedCase.currentStatus }
            val cleanOrders = newOrdersSummary.trim().ifBlank { trackedCase.availableOrdersSummary.orEmpty() }

            val diffParts = mutableListOf<String>()
            if (trackedCase.currentStatus != cleanStatus) {
                diffParts.add("Status: ${trackedCase.currentStatus} -> $cleanStatus")
            }
            if (trackedCase.nextHearingDate.orEmpty() != cleanHearing && cleanHearing.isNotBlank()) {
                diffParts.add("Next Hearing: ${trackedCase.nextHearingDate ?: "Not set"} -> $cleanHearing")
            }
            if (cleanOrders.isNotBlank() && cleanOrders != trackedCase.availableOrdersSummary.orEmpty()) {
                diffParts.add("Orders updated")
            }

            val changeLog = if (diffParts.isEmpty()) {
                "${todayString()} | Re-verified on official portal (no status change)"
            } else {
                "${todayString()} | Official portal re-verified | ${diffParts.joinToString("; ")}"
            }
            val updatedLogs = (trackedCase.timelineLogs + changeLog).takeLast(50)
            val res = firestoreRepo.updateTrackedCase(
                caseId = trackedCase.id,
                nextHearingDate = cleanHearing.ifBlank { trackedCase.nextHearingDate },
                currentStatus = cleanStatus,
                currentStage = newStage.ifBlank { trackedCase.currentStage },
                verificationNote = "User verified on official court portal ($verifiedStamp)",
                lastVerifiedAtText = verifiedStamp,
                availableOrdersSummary = cleanOrders.ifBlank { null },
                timelineLogs = updatedLogs
            )
            if (res.isSuccess && (trackedCase.currentStatus != cleanStatus ||
                    (cleanHearing.isNotBlank() && trackedCase.nextHearingDate.orEmpty() != cleanHearing))
            ) {
                firestoreRepo.createReminder(
                    LegalReminder(
                        title = "Case Update: ${trackedCase.caseTitle.take(100)}",
                        notes = changeLog.take(900),
                        dueDateText = cleanHearing.ifBlank { todayString() }.take(40),
                        sourceType = ReminderSource.CASE_UPDATE.name,
                        linkedCaseId = trackedCase.id,
                        completed = false
                    )
                )
            }
            _statusBanner.value = if (res.isSuccess) "Case status & verification timeline updated." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun deleteTrackedCase(caseId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteTrackedCase(caseId)
            if (res.isFailure) _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
        }
    }

    fun deleteDocumentRecord(docId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteDocumentRecord(docId)
            if (res.isFailure) _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
        }
    }

    fun addReminder(title: String, dueDate: String, notes: String) {
        viewModelScope.launch {
            val res = firestoreRepo.createReminder(
                LegalReminder(
                    title = title,
                    dueDateText = dueDate.ifBlank { todayString() },
                    notes = notes.ifBlank { null },
                    sourceType = ReminderSource.USER_REMINDER.name,
                    completed = false
                )
            )
            _statusBanner.value = if (res.isSuccess) "Reminder saved." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun toggleReminder(reminder: LegalReminder) {
        viewModelScope.launch {
            firestoreRepo.toggleReminderCompleted(reminder.id, !reminder.completed)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteReminder(reminderId)
        }
    }

    fun bookmarkSection(section: SectionCandidate) {
        viewModelScope.launch {
            val res = firestoreRepo.createBookmark(
                LegalBookmark(
                    bookmarkType = BookmarkType.SECTION.name,
                    title = "${section.actName} Sec. ${section.sectionNumber}",
                    subtitle = section.officialHeading,
                    citationOrAct = section.actName,
                    summary = section.simpleExplanation,
                    officialUrl = section.officialSourceUrl.ifBlank { "https://www.indiacode.nic.in/" }
                )
            )
            _statusBanner.value = if (res.isSuccess) "Section bookmarked." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun bookmarkJudgment(judgment: JudgmentItem) {
        viewModelScope.launch {
            val res = firestoreRepo.createBookmark(
                LegalBookmark(
                    bookmarkType = BookmarkType.JUDGMENT.name,
                    title = judgment.caseName,
                    subtitle = "${judgment.court} (${judgment.decisionDate})",
                    citationOrAct = judgment.citation.ifBlank { judgment.court },
                    summary = judgment.summary,
                    officialUrl = judgment.officialUrl.ifBlank { "https://judgments.ecourts.gov.in/" }
                )
            )
            _statusBanner.value = if (res.isSuccess) "Judgment bookmarked." else {
                friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteBookmark(bookmarkId)
        }
    }

    fun exportAllPersonalData(onJsonReady: (String) -> Unit) {
        viewModelScope.launch {
            val res = firestoreRepo.exportAllUserDataJson()
            if (res.isSuccess) {
                onJsonReady(res.getOrThrow())
            } else {
                _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    fun deleteAllPersonalData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteAllUserData()
            if (res.isSuccess) {
                onDeleted()
            } else {
                _statusBanner.value = friendlyFirestoreMessage(res.exceptionOrNull() ?: Exception())
            }
        }
    }

    // --- HELPERS ---

    private fun <T> Flow<T>.toUiStateFlow(errorMsg: String): StateFlow<UiState<T>> =
        mapToUiState(errorMsg)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun <T> Flow<T>.mapToUiState(errorMsg: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorMsg, rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }

    private fun friendlyAiError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        val lower = msg.lowercase()
        return when {
            e is QuotaExceededException || "429" in msg || "quota" in lower || "resource_exhausted" in lower ->
                "AI request quota reached for now. Please wait a moment and try again."
            "403" in msg || "app check" in lower ->
                "App Check attestation failed (HTTP 403). Please reopen the app or verify Firebase App Check."
            e is org.json.JSONException || "malformed" in lower || "unterminated" in lower ->
                "The AI returned an incomplete structured response. Please tap retry."
            e is java.net.UnknownHostException || e is java.net.ConnectException ||
                "network" in lower || "unable to resolve host" in lower || "failed to connect" in lower ->
                "Network unavailable. Please check your internet connection."
            else -> msg.ifBlank { "AI service error. Please try again." }
        }
    }

    private fun inferTopic(text: String): String {
        val lower = text.lowercase()
        return when {
            "salary" in lower || "employer" in lower || "job" in lower -> "Employment"
            "fir" in lower || "police" in lower || "arrest" in lower || "threat" in lower -> "Criminal / Police"
            "landlord" in lower || "deposit" in lower || "rent" in lower || "property" in lower -> "Property / Tenancy"
            "fraud" in lower || "scam" in lower || "upi" in lower || "cyber" in lower -> "Cyber & Fraud"
            "consumer" in lower || "refund" in lower || "defective" in lower -> "Consumer"
            "court" in lower || "case" in lower || "hearing" in lower -> "Court Case"
            else -> "Legal Advice"
        }
    }

    private fun todayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun todayTimeString(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
}
