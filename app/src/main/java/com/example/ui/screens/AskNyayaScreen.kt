package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.EmergencyAlertInfo
import com.example.data.LegalKnowledgeCatalog
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.GroundedSource
import com.example.model.NyayaLanguage
import com.example.model.ResponseMode
import com.example.model.SourceVerificationStatus
import com.example.model.UiState
import com.example.ui.components.AttachmentPickerSheet
import com.example.ui.components.AttachmentStripPreview
import com.example.ui.components.GroundedSourcesStrip
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.NyayaErrorCard
import com.example.ui.components.NyayaLanguageBar
import com.example.ui.components.PulsingMicIcon
import com.example.ui.components.ResponseModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.UrgentEmergencyBanner
import com.example.ui.localizedStrings
import com.example.util.DocumentFileParser
import com.example.util.ParsedLegalDocument
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskNyayaScreen(
    selectedLanguage: NyayaLanguage,
    responseMode: ResponseMode,
    conversationsState: UiState<List<Conversation>>,
    activeConversationId: String?,
    messagesState: UiState<List<ChatMessage>>,
    isStreaming: Boolean,
    streamingText: String,
    stageLabel: String,
    chatError: String?,
    failedDraft: String?,
    pendingAttachments: List<ParsedLegalDocument>,
    latestGroundedSources: List<GroundedSource>,
    latestVerificationStatus: SourceVerificationStatus?,
    latestResponseModeUsed: ResponseMode?,
    emergencyAlert: EmergencyAlertInfo?,
    isListeningVoice: Boolean,
    isSpeakingVoice: Boolean,
    voiceRmsLevel: Float,
    onSelectLanguage: (NyayaLanguage) -> Unit,
    onSelectResponseMode: (ResponseMode) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAddAttachments: (List<ParsedLegalDocument>) -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerateLast: () -> Unit,
    onRetryFailed: () -> Unit,
    onSaveMatter: (String, String) -> Unit,
    onOpenToolRoute: (LegalShortcutDestination) -> Unit,
    onStartVoiceInput: (onRecognized: (String) -> Unit, onPartial: (String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onRepeatSpeech: () -> Unit,
    onStopSpeech: () -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = remember(selectedLanguage) { localizedStrings(selectedLanguage) }
    val contentDirection = if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    var inputText by remember { mutableStateOf("") }
    var baseTextBeforeMic by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isReadingFile by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val isNearBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount == 0 || lastVisible >= (layoutInfo.totalItemsCount - 2)
        }
    }

    LaunchedEffect(failedDraft) {
        if (!failedDraft.isNullOrBlank() && inputText.isBlank()) {
            inputText = failedDraft
        }
    }

    val beginDictation: () -> Unit = {
        baseTextBeforeMic = inputText.trim()
        onStartVoiceInput(
            { spoken ->
                inputText = if (baseTextBeforeMic.isBlank()) spoken else "$baseTextBeforeMic $spoken"
                baseTextBeforeMic = inputText.trim()
            },
            { partial ->
                inputText = if (baseTextBeforeMic.isBlank()) partial else "$baseTextBeforeMic $partial"
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginDictation()
        } else {
            onReportError("Microphone permission is needed for voice input.")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isReadingFile = true
                uploadError = null
                val parsed = DocumentFileParser.readUriAsync(context, uri)
                isReadingFile = false
                if (parsed.errorMessage != null) {
                    uploadError = parsed.errorMessage
                } else {
                    onAddAttachments(listOf(parsed))
                }
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isReadingFile = true
                uploadError = null
                val parsedList = DocumentFileParser.readUrisAsync(context, uris, maxCount = 4)
                isReadingFile = false
                val errors = parsedList.mapNotNull { it.errorMessage }
                val valid = parsedList.filter { it.errorMessage == null }
                if (valid.isNotEmpty()) {
                    onAddAttachments(valid)
                }
                if (errors.isNotEmpty()) {
                    uploadError = errors.first()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            scope.launch {
                isReadingFile = true
                uploadError = null
                val parsed = DocumentFileParser.readUriAsync(context, uri)
                isReadingFile = false
                if (parsed.errorMessage != null) {
                    uploadError = parsed.errorMessage
                } else {
                    onAddAttachments(listOf(parsed))
                }
            }
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, isStreaming) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0 && (messages.isNotEmpty() || isStreaming)) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }
    LaunchedEffect(streamingText.length) {
        if (isStreaming && isNearBottom && streamingText.isNotEmpty()) {
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0) {
                listState.scrollToItem(total - 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Top Action Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.askTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSpeakingVoice) {
                            IconButton(
                                onClick = onStopSpeech,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.StopCircle,
                                    contentDescription = "Interrupt speech",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onRepeatSpeech,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "Repeat last voice reply",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Conversation history",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddComment,
                                contentDescription = "Start new consultation",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                NyayaLanguageBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
                ResponseModeToggle(
                    selectedMode = responseMode,
                    quickLabel = strings.quickAnswer,
                    researchLabel = strings.legalResearch,
                    onSelectMode = onSelectResponseMode,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Chat Body
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (emergencyAlert != null) {
                item(key = "emergency_banner") {
                    UrgentEmergencyBanner(alert = emergencyAlert)
                }
            }

            if (messages.isEmpty() && !isStreaming) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LegalDisclaimerBanner(
                            text = "Tell NYAYA AI your situation in plain words or speak using the microphone. Simple questions get quick answers; complex situations retrieve Indian & state statutes."
                        )
                        Text(
                            text = "Tap an example to start:",
                            style = MaterialTheme.typography.titleSmall
                        )
                        LegalKnowledgeCatalog.suggestedPrompts.take(6).forEach { prompt ->
                            Surface(
                                onClick = { onSendMessage(prompt) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            val lastModelIndex = messages.indexOfLast { it.role == "model" }
            itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                val isLatestModel = index == lastModelIndex && !isStreaming
                ChatBubble(
                    message = msg,
                    isRtl = contentDirection == LayoutDirection.Rtl,
                    showRegenerate = isLatestModel,
                    groundedSources = if (isLatestModel) latestGroundedSources else emptyList(),
                    verificationStatus = if (isLatestModel) latestVerificationStatus else null,
                    responseModeBadge = if (isLatestModel) latestResponseModeUsed else null,
                    onSpeak = { onSpeakText(msg.text) },
                    onRegenerate = onRegenerateLast,
                    onSaveMatter = {
                        onSaveMatter(
                            msg.text.lineSequence().firstOrNull()?.take(80) ?: "AI Consultation",
                            msg.text
                        )
                    }
                )
            }

            if (isStreaming) {
                item(key = "streaming_bubble") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stageLabel.ifBlank { "Preparing your answer..." },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                TextButton(
                                    onClick = onStopGeneration,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Stop", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (streamingText.isNotBlank()) {
                                Text(
                                    text = streamingText,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }

            if (messages.isNotEmpty() && !isStreaming) {
                item(key = "one_tap_actions") {
                    val lastModelMsg = messages.lastOrNull { it.role == "model" }?.text.orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "One-tap next actions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { onSendMessage("Explain this further in simpler everyday words.") },
                                label = { Text(strings.explainFurther) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            AssistChip(
                                onClick = { onSendMessage("What exact step should I take next?") },
                                label = { Text(strings.whatNext) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            AssistChip(
                                onClick = { onOpenToolRoute(LegalShortcutDestination.SECTIONS) },
                                label = { Text(strings.findSections) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            AssistChip(
                                onClick = { onSendMessage("Show relevant real Indian Supreme Court or High Court judgments for this issue.") },
                                label = { Text(strings.findJudgments) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            AssistChip(
                                onClick = { onOpenToolRoute(LegalShortcutDestination.GENERATOR) },
                                label = { Text(strings.draftComplaint) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            AssistChip(
                                onClick = { onOpenToolRoute(LegalShortcutDestination.DOCUMENTS) },
                                label = { Text("Analyze document") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            if (lastModelMsg.isNotBlank()) {
                                AssistChip(
                                    onClick = {
                                        val title = messages.firstOrNull { it.role == "user" }?.text?.take(80)
                                            ?: "Saved Consultation"
                                        onSaveMatter(title, lastModelMsg)
                                    },
                                    label = { Text(strings.saveMatter) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
            }

            if (chatError != null) {
                item(key = "chat_error") {
                    NyayaErrorCard(
                        message = chatError,
                        onRetry = if (!failedDraft.isNullOrBlank()) onRetryFailed else null
                    )
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (isListeningVoice) {
                    Row(
                        modifier = Modifier.padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PulsingMicIcon(
                            isListening = true,
                            rmsLevel = voiceRmsLevel,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.listeningHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (isReadingFile) {
                    Row(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Processing attachment...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (pendingAttachments.isNotEmpty()) {
                    AttachmentStripPreview(
                        attachments = pendingAttachments,
                        onRemoveAt = onRemoveAttachment,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                if (uploadError != null) {
                    Text(
                        text = uploadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { showAttachSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_attach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Attach photo or legal document",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isListeningVoice) {
                                onStopVoiceInput()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginDictation()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isListeningVoice) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_mic_button")
                    ) {
                        PulsingMicIcon(
                            isListening = isListeningVoice,
                            rmsLevel = voiceRmsLevel
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = if (isListeningVoice) strings.listeningHint else strings.chatPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )
                    }

                    if (isStreaming) {
                        FilledIconButton(
                            onClick = onStopGeneration,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Stop AI generation"
                            )
                        }
                    } else {
                        FilledIconButton(
                            onClick = {
                                if (isListeningVoice) onStopVoiceInput()
                                val toSend = inputText
                                inputText = ""
                                baseTextBeforeMic = ""
                                onSendMessage(toSend)
                            },
                            enabled = inputText.isNotBlank() || pendingAttachments.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAttachSheet) {
        AttachmentPickerSheet(
            title = strings.attachTitle,
            takePhotoLabel = strings.takePhoto,
            choosePhotosLabel = strings.choosePhotos,
            uploadDocLabel = strings.uploadDocument,
            onTakePhoto = {
                runCatching {
                    val uri = DocumentFileParser.createTempCameraUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                }.onFailure { err ->
                    onReportError(err.localizedMessage ?: "Unable to open camera.")
                }
            },
            onChoosePhotos = {
                multiPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onUploadDoc = {
                docPicker.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "text/plain",
                        "image/*"
                    )
                )
            },
            onDismiss = { showAttachSheet = false }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Conversations", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = {
                            onNewChat()
                            showHistorySheet = false
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("+ New Chat")
                    }
                }
                HorizontalDivider()
                val convs = (conversationsState as? UiState.Success)?.data.orEmpty()
                if (convs.isEmpty()) {
                    Text(
                        text = "No past consultations yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(convs, key = { _, c -> c.id }) { _, conv ->
                            Surface(
                                onClick = {
                                    onSelectConversation(conv.id)
                                    showHistorySheet = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (conv.id == activeConversationId) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${conv.topic} • ${conv.messageCount} messages",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteConversation(conv.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete conversation",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isRtl: Boolean,
    showRegenerate: Boolean,
    groundedSources: List<GroundedSource>,
    verificationStatus: SourceVerificationStatus?,
    responseModeBadge: ResponseMode?,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    onSaveMatter: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val isUser = message.role == "user"
    val bubbleDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        if (isUser) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides bubbleDirection) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "NYAYA AI Advocate",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (responseModeBadge != null) {
                                StatusBadge(text = responseModeBadge.shortLabel)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(message.text))
                                    copied = true
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onSpeak,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Read aloud",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (showRegenerate) {
                                IconButton(
                                    onClick = onRegenerate,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Regenerate answer",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onSaveMatter,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BookmarkAdd,
                                    contentDescription = "Save to Legal Matters",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides bubbleDirection) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (verificationStatus != null || groundedSources.isNotEmpty()) {
                        HorizontalDivider()
                        GroundedSourcesStrip(
                            status = verificationStatus,
                            sources = groundedSources
                        )
                    }
                }
            }
        }
    }
}
