package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.NyayaAiService
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.NyayaFirestoreRepository
import com.example.data.UserPreferencesRepository
import com.example.model.UiState
import com.example.ui.screens.AskNyayaScreen
import com.example.ui.screens.DocumentAnalyzerScreen
import com.example.ui.screens.DocumentGeneratorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IpcBnsComparisonScreen
import com.example.ui.screens.JudgmentResearchScreen
import com.example.ui.screens.LegalHelpHubScreen
import com.example.ui.screens.LegalHelpToolRoute
import com.example.ui.screens.LegalShortcutDestination
import com.example.ui.screens.MyMattersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SectionFinderScreen
import com.example.ui.screens.UnderstandMyCaseScreen
import com.example.ui.theme.NyayaTheme
import com.example.util.VoiceAdvocateManager
import com.example.viewmodel.NyayaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class NyayaNavTab(
    val label: String,
    val icon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, "nav_home"),
    ASK_NYAYA("Ask NYAYA", Icons.AutoMirrored.Filled.Chat, "nav_ask_nyaya"),
    MY_MATTERS("My Matters", Icons.Filled.FolderOpen, "nav_my_matters"),
    LEGAL_HELP("Legal Help", Icons.Filled.AccountBalance, "nav_legal_help"),
    PROFILE("Profile", Icons.Filled.Person, "nav_profile")
}

@Composable
fun NyayaApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )
    val prefsRepo = remember(appContext) { UserPreferencesRepository(appContext) }
    val savedTheme by prefsRepo.themePreference.collectAsStateWithLifecycle(
        initialValue = com.example.ui.theme.ThemePreference.LIGHT
    )

    val user = currentUser
    if (user == null) {
        NyayaTheme(themePreference = savedTheme) {
            AuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: NyayaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        NyayaViewModel(
                            firestoreRepo = NyayaFirestoreRepository(appContext),
                            prefsRepo = UserPreferencesRepository(appContext),
                            aiService = NyayaAiService(),
                            currentUserId = uid
                        )
                    }
                }
            )
            AuthenticatedNyayaWorkspace(
                viewModel = viewModel,
                displayName = user.displayName ?: "Citizen",
                email = user.email
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthenticatedNyayaWorkspace(
    viewModel: NyayaViewModel,
    displayName: String,
    email: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceManager = remember(context) { VoiceAdvocateManager(context) }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val responseMode by viewModel.responseMode.collectAsStateWithLifecycle()
    val strings = remember(selectedLanguage) { localizedStrings(selectedLanguage) }
    val performanceSummary by viewModel.performanceSummary.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val mattersState by viewModel.mattersState.collectAsStateWithLifecycle()
    val trackedCasesState by viewModel.trackedCasesState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()

    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val chatStageLabel by viewModel.chatStageLabel.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val failedChatDraft by viewModel.failedChatDraft.collectAsStateWithLifecycle()
    val pendingChatAttachments by viewModel.pendingChatAttachments.collectAsStateWithLifecycle()
    val latestChatGroundedSources by viewModel.latestChatGroundedSources.collectAsStateWithLifecycle()
    val latestChatVerificationStatus by viewModel.latestChatVerificationStatus.collectAsStateWithLifecycle()
    val latestChatResponseMode by viewModel.latestChatResponseMode.collectAsStateWithLifecycle()
    val activeEmergencyAlert by viewModel.activeEmergencyAlert.collectAsStateWithLifecycle()

    val researchStageLabel by viewModel.researchStageLabel.collectAsStateWithLifecycle()
    val sectionState by viewModel.sectionState.collectAsStateWithLifecycle()
    val ipcBnsState by viewModel.ipcBnsState.collectAsStateWithLifecycle()
    val judgmentState by viewModel.judgmentState.collectAsStateWithLifecycle()
    val docAnalysisState by viewModel.docAnalysisState.collectAsStateWithLifecycle()
    val draftState by viewModel.draftState.collectAsStateWithLifecycle()
    val caseIntelState by viewModel.caseIntelState.collectAsStateWithLifecycle()

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isListeningVoice by voiceManager.listening.collectAsStateWithLifecycle()
    val isSpeakingVoice by voiceManager.speaking.collectAsStateWithLifecycle()
    val voiceRmsLevel by voiceManager.rmsLevel.collectAsStateWithLifecycle()
    val voiceError by voiceManager.voiceError.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(NyayaNavTab.HOME) }
    var myMattersTab by remember { mutableIntStateOf(0) }
    var legalHelpTool by remember { mutableStateOf(LegalHelpToolRoute.HUB) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(voiceError) {
        val msg = voiceError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            voiceManager.clearError()
        }
    }

    LaunchedEffect(currentTab) {
        voiceManager.stopListening()
    }

    val navigateToShortcut: (LegalShortcutDestination) -> Unit = { dest ->
        when (dest) {
            LegalShortcutDestination.ASK_NYAYA -> currentTab = NyayaNavTab.ASK_NYAYA
            LegalShortcutDestination.DOCUMENTS -> {
                legalHelpTool = LegalHelpToolRoute.DOCUMENT_ANALYZER
                currentTab = NyayaNavTab.LEGAL_HELP
            }
            LegalShortcutDestination.SECTIONS -> {
                legalHelpTool = LegalHelpToolRoute.SECTION_FINDER
                currentTab = NyayaNavTab.LEGAL_HELP
            }
            LegalShortcutDestination.COURT_TRACKER -> {
                myMattersTab = 1
                currentTab = NyayaNavTab.MY_MATTERS
            }
            LegalShortcutDestination.GENERATOR -> {
                legalHelpTool = LegalHelpToolRoute.DOCUMENT_GENERATOR
                currentTab = NyayaNavTab.LEGAL_HELP
            }
            LegalShortcutDestination.RIGHTS -> {
                legalHelpTool = LegalHelpToolRoute.KNOW_YOUR_RIGHTS
                currentTab = NyayaNavTab.LEGAL_HELP
            }
            LegalShortcutDestination.MY_MATTERS -> {
                myMattersTab = 0
                currentTab = NyayaNavTab.MY_MATTERS
            }
        }
    }

    val askAiFromTool: (String) -> Unit = { prompt ->
        viewModel.startNewConversation()
        currentTab = NyayaNavTab.ASK_NYAYA
        viewModel.sendChatMessage(prompt)
    }

    val defaultJurisdiction = (userProfileState as? UiState.Success)?.data?.jurisdictionState ?: "Tamil Nadu"

    BackHandler(enabled = currentTab != NyayaNavTab.HOME) {
        currentTab = NyayaNavTab.HOME
    }

    NyayaTheme(themePreference = themePreference) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val imeVisible = WindowInsets.isImeVisible

            Scaffold(
                // Exclude IME here so child AskNyayaScreen.imePadding() positions the composer flush above the keyboard cleanly.
                contentWindowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                ),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && !imeVisible) {
                        NavigationBar {
                            NyayaNavTab.entries.forEach { tab ->
                                val localizedLabel = when (tab) {
                                    NyayaNavTab.HOME -> strings.navHome
                                    NyayaNavTab.ASK_NYAYA -> strings.navAsk
                                    NyayaNavTab.MY_MATTERS -> strings.navMatters
                                    NyayaNavTab.LEGAL_HELP -> strings.navHelp
                                    NyayaNavTab.PROFILE -> strings.navProfile
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        if (tab == NyayaNavTab.LEGAL_HELP && currentTab == NyayaNavTab.LEGAL_HELP) {
                                            legalHelpTool = LegalHelpToolRoute.HUB
                                        }
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = localizedLabel) },
                                    label = {
                                        Text(
                                            text = localizedLabel,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    alwaysShowLabel = true,
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            NyayaNavTab.entries.forEach { tab ->
                                val localizedLabel = when (tab) {
                                    NyayaNavTab.HOME -> strings.navHome
                                    NyayaNavTab.ASK_NYAYA -> strings.navAsk
                                    NyayaNavTab.MY_MATTERS -> strings.navMatters
                                    NyayaNavTab.LEGAL_HELP -> strings.navHelp
                                    NyayaNavTab.PROFILE -> strings.navProfile
                                }
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        if (tab == NyayaNavTab.LEGAL_HELP && currentTab == NyayaNavTab.LEGAL_HELP) {
                                            legalHelpTool = LegalHelpToolRoute.HUB
                                        }
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = localizedLabel) },
                                    label = {
                                        Text(
                                            text = localizedLabel,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxSize()
                        ) {
                            when (currentTab) {
                                NyayaNavTab.HOME -> HomeScreen(
                                    displayName = displayName,
                                    selectedLanguage = selectedLanguage,
                                    responseMode = responseMode,
                                    isListeningVoice = isListeningVoice,
                                    voiceRmsLevel = voiceRmsLevel,
                                    conversationsState = conversationsState,
                                    mattersState = mattersState,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSelectResponseMode = viewModel::setResponseMode,
                                    onAskPrompt = { prompt, docs ->
                                        viewModel.startNewConversation()
                                        viewModel.setChatAttachments(docs)
                                        currentTab = NyayaNavTab.ASK_NYAYA
                                        viewModel.sendChatMessage(prompt)
                                    },
                                    onStartVoiceInput = { onRecognized, onPartial ->
                                        voiceManager.startListening(selectedLanguage, onRecognized, onPartial)
                                    },
                                    onStopVoiceInput = { voiceManager.stopListening() },
                                    onOpenShortcut = navigateToShortcut,
                                    onOpenConversation = { convId ->
                                        viewModel.selectConversation(convId)
                                        currentTab = NyayaNavTab.ASK_NYAYA
                                    },
                                    onReportError = viewModel::showBannerMessage
                                )

                                NyayaNavTab.ASK_NYAYA -> AskNyayaScreen(
                                    selectedLanguage = selectedLanguage,
                                    responseMode = responseMode,
                                    conversationsState = conversationsState,
                                    activeConversationId = activeConversationId,
                                    messagesState = activeMessagesState,
                                    isStreaming = isChatStreaming,
                                    streamingText = streamingText,
                                    stageLabel = chatStageLabel,
                                    chatError = chatError,
                                    failedDraft = failedChatDraft,
                                    pendingAttachments = pendingChatAttachments,
                                    latestGroundedSources = latestChatGroundedSources,
                                    latestVerificationStatus = latestChatVerificationStatus,
                                    latestResponseModeUsed = latestChatResponseMode,
                                    emergencyAlert = activeEmergencyAlert,
                                    isListeningVoice = isListeningVoice,
                                    isSpeakingVoice = isSpeakingVoice,
                                    voiceRmsLevel = voiceRmsLevel,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSelectResponseMode = viewModel::setResponseMode,
                                    onNewChat = viewModel::startNewConversation,
                                    onSelectConversation = viewModel::selectConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onAddAttachments = viewModel::addChatAttachments,
                                    onRemoveAttachment = viewModel::removeChatAttachment,
                                    onSendMessage = viewModel::sendChatMessage,
                                    onStopGeneration = viewModel::stopChatGeneration,
                                    onRegenerateLast = viewModel::regenerateLastResponse,
                                    onRetryFailed = viewModel::retryFailedChatPrompt,
                                    onSaveMatter = viewModel::saveConversationAsMatter,
                                    onOpenToolRoute = navigateToShortcut,
                                    onStartVoiceInput = { onRecognized, onPartial ->
                                        voiceManager.startListening(selectedLanguage, onRecognized, onPartial)
                                    },
                                    onStopVoiceInput = { voiceManager.stopListening() },
                                    onSpeakText = { text ->
                                        voiceManager.speak(text, selectedLanguage)
                                    },
                                    onRepeatSpeech = { voiceManager.repeatLast() },
                                    onStopSpeech = { voiceManager.stopSpeaking() },
                                    onReportError = viewModel::showBannerMessage
                                )

                                NyayaNavTab.MY_MATTERS -> MyMattersScreen(
                                    selectedTab = myMattersTab,
                                    onSelectTab = { myMattersTab = it },
                                    mattersState = mattersState,
                                    trackedCasesState = trackedCasesState,
                                    documentsState = documentsState,
                                    remindersState = remindersState,
                                    bookmarksState = bookmarksState,
                                    onCreateMatter = viewModel::createManualMatter,
                                    onUpdateMatter = viewModel::updateMatterProgress,
                                    onDeleteMatter = viewModel::deleteMatter,
                                    onAddTrackedCase = viewModel::addTrackedCase,
                                    onUpdateTrackedCase = viewModel::updateTrackedCaseVerification,
                                    onDeleteTrackedCase = viewModel::deleteTrackedCase,
                                    onUpdateSavedDraft = viewModel::updateSavedDraft,
                                    onDeleteDocument = viewModel::deleteDocumentRecord,
                                    onAddReminder = viewModel::addReminder,
                                    onToggleReminder = viewModel::toggleReminder,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onReportError = viewModel::showBannerMessage
                                )

                                NyayaNavTab.LEGAL_HELP -> LegalHelpHubScreen(
                                    activeTool = legalHelpTool,
                                    onSelectTool = { legalHelpTool = it },
                                    onAskAiWithPrompt = askAiFromTool,
                                    sectionFinderContent = {
                                        SectionFinderScreen(
                                            state = sectionState,
                                            stageLabel = researchStageLabel,
                                            onFindSections = viewModel::findSections,
                                            onBookmarkSection = viewModel::bookmarkSection,
                                            onAskAi = askAiFromTool
                                        )
                                    },
                                    ipcBnsContent = {
                                        IpcBnsComparisonScreen(
                                            state = ipcBnsState,
                                            stageLabel = researchStageLabel,
                                            onCompare = viewModel::compareIpcToBns
                                        )
                                    },
                                    judgmentsContent = {
                                        JudgmentResearchScreen(
                                            state = judgmentState,
                                            stageLabel = researchStageLabel,
                                            onSearchJudgments = viewModel::researchJudgments,
                                            onBookmarkJudgment = viewModel::bookmarkJudgment
                                        )
                                    },
                                    docAnalyzerContent = {
                                        DocumentAnalyzerScreen(
                                            state = docAnalysisState,
                                            stageLabel = researchStageLabel,
                                            onAnalyze = viewModel::analyzeUploadedDocument,
                                            onSaveAnalysis = viewModel::saveDocumentAnalysis,
                                            onAskAi = askAiFromTool,
                                            onReportError = viewModel::showBannerMessage
                                        )
                                    },
                                    docGeneratorContent = {
                                        DocumentGeneratorScreen(
                                            state = draftState,
                                            stageLabel = researchStageLabel,
                                            defaultJurisdiction = defaultJurisdiction,
                                            onGenerateDraft = viewModel::generateLegalDraft,
                                            onSaveDraft = viewModel::saveLegalDraft,
                                            onReportError = viewModel::showBannerMessage
                                        )
                                    },
                                    understandCaseContent = {
                                        UnderstandMyCaseScreen(
                                            state = caseIntelState,
                                            stageLabel = researchStageLabel,
                                            onAnalyzeCase = viewModel::analyzeCaseIntelligence,
                                            onSaveAsMatter = viewModel::saveCaseReportAsMatter,
                                            onAskAi = askAiFromTool
                                        )
                                    }
                                )

                                NyayaNavTab.PROFILE -> ProfileScreen(
                                    displayName = displayName,
                                    email = email,
                                    themePreference = themePreference,
                                    selectedLanguage = selectedLanguage,
                                    userProfileState = userProfileState,
                                    performanceSummary = performanceSummary,
                                    onSelectTheme = viewModel::setThemePreference,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSavePreferences = viewModel::updateProfileSettings,
                                    onExportPersonalData = viewModel::exportAllPersonalData,
                                    onDeletePersonalData = {
                                        viewModel.deleteAllPersonalData {
                                            signOut(credentialManager, scope)
                                        }
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    },
                                    onReportError = viewModel::showBannerMessage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
