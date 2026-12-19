package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LegalKnowledgeCatalog
import com.example.model.Conversation
import com.example.model.LegalMatter
import com.example.model.NyayaLanguage
import com.example.model.ResponseMode
import com.example.model.UiState
import com.example.ui.components.AttachmentPickerSheet
import com.example.ui.components.AttachmentStripPreview
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.NyayaLanguageBar
import com.example.ui.components.PulsingMicIcon
import com.example.ui.components.ResponseModeToggle
import com.example.ui.components.SectionHeaderRow
import com.example.ui.localizedStrings
import com.example.ui.theme.NyayaGold
import com.example.ui.theme.NyayaNavyDeep
import com.example.util.DocumentFileParser
import com.example.util.ParsedLegalDocument
import kotlinx.coroutines.launch

enum class LegalShortcutDestination {
    ASK_NYAYA,
    DOCUMENTS,
    SECTIONS,
    COURT_TRACKER,
    GENERATOR,
    RIGHTS,
    MY_MATTERS
}

@Composable
fun HomeScreen(
    displayName: String,
    selectedLanguage: NyayaLanguage,
    responseMode: ResponseMode,
    isListeningVoice: Boolean,
    voiceRmsLevel: Float,
    conversationsState: UiState<List<Conversation>>,
    mattersState: UiState<List<LegalMatter>>,
    onSelectLanguage: (NyayaLanguage) -> Unit,
    onSelectResponseMode: (ResponseMode) -> Unit,
    onAskPrompt: (String, List<ParsedLegalDocument>) -> Unit,
    onStartVoiceInput: (onRecognized: (String) -> Unit, onPartial: (String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onOpenShortcut: (LegalShortcutDestination) -> Unit,
    onOpenConversation: (String) -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = remember(selectedLanguage) { localizedStrings(selectedLanguage) }
    var problemInput by remember { mutableStateOf("") }
    var baseTextBeforeMic by remember { mutableStateOf("") }
    var attachedDocs by remember { mutableStateOf<List<ParsedLegalDocument>>(emptyList()) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isReadingFile by remember { mutableStateOf(false) }
    var localUploadError by remember { mutableStateOf<String?>(null) }

    val beginDictation: () -> Unit = {
        baseTextBeforeMic = problemInput.trim()
        onStartVoiceInput(
            { spoken ->
                problemInput = if (baseTextBeforeMic.isBlank()) spoken else "$baseTextBeforeMic $spoken"
                baseTextBeforeMic = problemInput.trim()
            },
            { partial ->
                problemInput = if (baseTextBeforeMic.isBlank()) partial else "$baseTextBeforeMic $partial"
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

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isReadingFile = true
                localUploadError = null
                val parsed = DocumentFileParser.readUriAsync(context, uri)
                isReadingFile = false
                if (parsed.errorMessage != null) {
                    localUploadError = parsed.errorMessage
                } else {
                    attachedDocs = (attachedDocs + parsed).take(4)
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
                localUploadError = null
                val parsedList = DocumentFileParser.readUrisAsync(context, uris, maxCount = 4)
                isReadingFile = false
                val errors = parsedList.mapNotNull { it.errorMessage }
                val valid = parsedList.filter { it.errorMessage == null }
                if (valid.isNotEmpty()) {
                    attachedDocs = (attachedDocs + valid).take(4)
                }
                if (errors.isNotEmpty()) {
                    localUploadError = errors.first()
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
                localUploadError = null
                val parsed = DocumentFileParser.readUriAsync(context, uri)
                isReadingFile = false
                if (parsed.errorMessage != null) {
                    localUploadError = parsed.errorMessage
                } else {
                    attachedDocs = (attachedDocs + parsed).take(4)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            // Greeting + Language Switcher
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.greetingPrefix}, ${displayName.substringBefore(" ").ifBlank { "Friend" }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = strings.homeHeadline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Balance,
                            contentDescription = "NYAYA AI Emblem",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                }
                NyayaLanguageBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }
        }

        // Prominent Pocket Advocate Input Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_advocate),
                            contentDescription = "Pocket Advocate Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            NyayaNavyDeep.copy(alpha = 0.92f),
                                            NyayaNavyDeep.copy(alpha = 0.50f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = "YOUR POCKET ADVOCATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = NyayaGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ResponseModeToggle(
                            selectedMode = responseMode,
                            quickLabel = strings.quickAnswer,
                            researchLabel = strings.legalResearch,
                            onSelectMode = onSelectResponseMode,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = problemInput,
                            onValueChange = { problemInput = it },
                            placeholder = {
                                Text(
                                    if (isListeningVoice) strings.listeningHint
                                    else strings.homeInputPlaceholder
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_problem_input")
                        )

                        if (isReadingFile) {
                            Row(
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

                        if (attachedDocs.isNotEmpty()) {
                            AttachmentStripPreview(
                                attachments = attachedDocs,
                                onRemoveAt = { idx ->
                                    attachedDocs = attachedDocs.toMutableList().apply { removeAt(idx) }
                                }
                            )
                        }

                        if (localUploadError != null) {
                            Text(
                                text = localUploadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { showAttachSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_upload_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AttachFile,
                                        contentDescription = "Attach photo or document",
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
                                        containerColor = if (isListeningVoice) MaterialTheme.colorScheme.errorContainer
                                        else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_mic_button")
                                ) {
                                    PulsingMicIcon(
                                        isListening = isListeningVoice,
                                        rmsLevel = voiceRmsLevel
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (isListeningVoice) onStopVoiceInput()
                                    val text = problemInput.trim()
                                    if (text.isNotEmpty() || attachedDocs.isNotEmpty()) {
                                        val docsToSend = attachedDocs
                                        problemInput = ""
                                        baseTextBeforeMic = ""
                                        attachedDocs = emptyList()
                                        onAskPrompt(text, docsToSend)
                                    }
                                },
                                enabled = problemInput.isNotBlank() || attachedDocs.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .widthIn(min = 124.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_send_button")
                            ) {
                                Text(strings.askNyayaButton, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send legal question",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7 Main Shortcuts (Responsive row/wrap with uniform card heights)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = strings.quickActionsTitle)
                val shortcuts = listOf(
                    Triple(strings.navAsk, Icons.AutoMirrored.Filled.Chat, LegalShortcutDestination.ASK_NYAYA),
                    Triple("Understand Docs", Icons.Filled.Description, LegalShortcutDestination.DOCUMENTS),
                    Triple(strings.findSections, Icons.Filled.Search, LegalShortcutDestination.SECTIONS),
                    Triple("Track Cases", Icons.Filled.AccountBalance, LegalShortcutDestination.COURT_TRACKER),
                    Triple("Create Drafts", Icons.Filled.Edit, LegalShortcutDestination.GENERATOR),
                    Triple("Know Your Rights", Icons.Filled.Shield, LegalShortcutDestination.RIGHTS),
                    Triple(strings.navMatters, Icons.Filled.FolderOpen, LegalShortcutDestination.MY_MATTERS)
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 600.dp) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            shortcuts.forEach { (title, icon, dest) ->
                                ShortcutTile(
                                    title = title,
                                    icon = icon,
                                    onClick = { onOpenShortcut(dest) }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            shortcuts.forEach { (title, icon, dest) ->
                                ShortcutTile(
                                    title = title,
                                    icon = icon,
                                    onClick = { onOpenShortcut(dest) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Suggested Everyday Questions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = "Common Everyday Problems")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LegalKnowledgeCatalog.suggestedPrompts) { question ->
                        AssistChip(
                            onClick = { onAskPrompt(question, emptyList()) },
                            label = {
                                Text(
                                    text = question,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }

        // Recent Conversations
        item {
            SectionHeaderRow(
                title = "Recent Consultations",
                actionLabel = "Open Chat",
                onAction = { onOpenShortcut(LegalShortcutDestination.ASK_NYAYA) }
            )
        }

        when (conversationsState) {
            is UiState.Success -> {
                val recent = conversationsState.data.take(3)
                if (recent.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Your saved AI consultations will appear here once you start a conversation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(recent, key = { it.id }) { conv ->
                        RecentConversationRow(
                            conversation = conv,
                            onClick = { onOpenConversation(conv.id) }
                        )
                    }
                }
            }
            is UiState.Loading -> {
                item {
                    Text(
                        text = "Loading your recent consultations...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> Unit
        }

        // Saved Matters Summary
        item {
            SectionHeaderRow(
                title = "My Legal Matters",
                actionLabel = "View All",
                onAction = { onOpenShortcut(LegalShortcutDestination.MY_MATTERS) }
            )
        }

        when (mattersState) {
            is UiState.Success -> {
                val matters = mattersState.data.take(3)
                if (matters.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Save any dispute, case analysis, or AI consultation to track timelines and documents privately.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(matters, key = { it.id }) { matter ->
                        Card(
                            onClick = { onOpenShortcut(LegalShortcutDestination.MY_MATTERS) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = matter.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${matter.category} • ${matter.jurisdiction} • ${matter.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open matter",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        item {
            LegalDisclaimerBanner()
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
                filePickerLauncher.launch(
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
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(128.dp)
            .heightIn(min = 108.dp)
            .minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentConversationRow(
    conversation: Conversation,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = conversation.lastMessagePreview ?: conversation.topic,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = conversation.languageCode,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
