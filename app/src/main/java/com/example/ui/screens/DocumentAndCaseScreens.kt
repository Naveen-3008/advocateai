package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CaseIntelligenceReport
import com.example.model.DocumentAnalysisResult
import com.example.model.LegalDraftResult
import com.example.model.UiState
import com.example.ui.components.AttachmentPreviewCard
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.NyayaErrorCard
import com.example.ui.components.NyayaSkeletonCard
import com.example.ui.components.OfficialSourceChip
import com.example.ui.components.StatusBadge
import com.example.util.DocumentExporter
import com.example.util.DocumentFileParser
import com.example.util.ParsedLegalDocument
import kotlinx.coroutines.launch

@Composable
fun DocumentAnalyzerScreen(
    state: UiState<DocumentAnalysisResult>,
    stageLabel: String = "",
    onAnalyze: (parsedDoc: ParsedLegalDocument?, pastedText: String, hint: String) -> Unit,
    onSaveAnalysis: (result: DocumentAnalysisResult, sourceName: String?, rawText: String) -> Unit,
    onAskAi: (String) -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var parsedDoc by remember { mutableStateOf<ParsedLegalDocument?>(null) }
    var pastedText by remember { mutableStateOf("") }
    var selectedHint by remember { mutableStateOf("FIR / Police Complaint") }
    var isReadingFile by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val hintTypes = listOf(
        "FIR / Police Complaint",
        "Charge Sheet / Final Report",
        "Legal Notice",
        "Contract / Rental Agreement",
        "Court Order / Summons"
    )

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
                    parsedDoc = parsed
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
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
                    parsedDoc = parsed
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Upload FIR, Notice, Order, or Contract", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Supports PDF, DOCX, TXT, and scanned photos. NYAYA distinguishes allegations from court findings and extracts deadlines.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hintTypes.forEach { hint ->
                            FilterChip(
                                selected = selectedHint == hint,
                                onClick = { selectedHint = hint },
                                label = { Text(hint, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                docPicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "text/plain",
                                        "image/*"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pick_legal_file_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF / DOCX / TXT")
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pick_legal_photo_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scanned Photo")
                        }
                    }

                    if (isReadingFile) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Reading uploaded document...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    parsedDoc?.let { doc ->
                        AttachmentPreviewCard(
                            document = doc,
                            onRemove = { parsedDoc = null }
                        )
                    }

                    if (uploadError != null) {
                        Text(
                            text = uploadError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = { pastedText = it },
                        placeholder = { Text("Or paste text from your FIR, notice, or agreement here...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doc_paste_input")
                    )

                    Button(
                        onClick = { onAnalyze(parsedDoc, pastedText, selectedHint) },
                        enabled = (parsedDoc != null || pastedText.isNotBlank()) && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("analyze_document_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze Document")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                item { NyayaSkeletonCard(stageLabel = stageLabel) }
                item { NyayaSkeletonCard() }
            }
            is UiState.Error -> {
                item {
                    NyayaErrorCard(
                        message = state.message,
                        onRetry = { onAnalyze(parsedDoc, pastedText, selectedHint) }
                    )
                }
            }
            is UiState.Success -> {
                val res = state.data
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                                Text(
                                    text = res.documentType,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(text = "DECODED")
                            }
                            if (res.caseOrReferenceDetails.isNotBlank()) {
                                Text("Reference / Case: ${res.caseOrReferenceDetails}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (res.policeStationOrCourt.isNotBlank()) {
                                Text("Authority / Court: ${res.policeStationOrCourt}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (res.parties.isNotBlank()) {
                                Text("Parties: ${res.parties}", style = MaterialTheme.typography.bodySmall)
                            }

                            HorizontalDivider()
                            Text("Plain-Language Summary", style = MaterialTheme.typography.titleSmall)
                            Text(res.simpleSummary, style = MaterialTheme.typography.bodyMedium)

                            if (res.allegationsVsFindingsNote.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Allegations vs. Charges vs. Court Findings",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(res.allegationsVsFindingsNote, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            BulletSection("Recorded Sections / Clauses", res.recordedSections)
                            BulletSection("Key Dates & Deadlines", res.keyDatesAndDeadlines)
                            BulletSection("Important Obligations", res.importantClausesAndObligations)
                            BulletSection("Risks & Missing Information", res.risksAndMissingInfo)
                            BulletSection("Legal Terms Explained", res.terminologyExplained)
                            BulletSection("Questions to Ask an Advocate", res.questionsForAdvocate)

                            if (res.officialVerificationUrls.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.officialVerificationUrls.forEachIndexed { idx, url ->
                                        OfficialSourceChip(label = "Official Link ${idx + 1}", url = url)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onSaveAnalysis(
                                            res,
                                            parsedDoc?.fileName,
                                            pastedText.ifBlank { parsedDoc?.extractedText.orEmpty() }
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Analysis")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val exportBody = buildString {
                                            appendLine("Document Type: ${res.documentType}")
                                            appendLine("Reference: ${res.caseOrReferenceDetails}")
                                            appendLine("Authority/Court: ${res.policeStationOrCourt}")
                                            appendLine("Parties: ${res.parties}\n")
                                            appendLine("Summary:\n${res.simpleSummary}\n")
                                            appendLine("Allegations vs Findings:\n${res.allegationsVsFindingsNote}\n")
                                            appendLine("Sections:\n${res.recordedSections.joinToString("\n• ", "• ")}\n")
                                            appendLine("Dates & Deadlines:\n${res.keyDatesAndDeadlines.joinToString("\n• ", "• ")}\n")
                                            appendLine("Questions for Advocate:\n${res.questionsForAdvocate.joinToString("\n• ", "• ")}")
                                        }
                                        scope.launch {
                                            DocumentExporter.exportAndSharePdfAsync(
                                                context = context,
                                                title = "Analysis_${res.documentType}",
                                                subtitle = res.caseOrReferenceDetails,
                                                bodyText = exportBody,
                                                isDraft = false
                                            ).onFailure { err ->
                                                onReportError(err.localizedMessage ?: "Unable to export PDF.")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export PDF")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onAskAi("I just analyzed a ${res.documentType} (${res.caseOrReferenceDetails}). Summary: ${res.simpleSummary}. What should my next steps be?")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Continue Discussion in Ask NYAYA")
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> {
                item { LegalDisclaimerBanner() }
            }
        }
    }
}

@Composable
fun DocumentGeneratorScreen(
    state: UiState<LegalDraftResult>,
    stageLabel: String = "",
    defaultJurisdiction: String,
    onGenerateDraft: (docType: String, facts: String, jurisdiction: String) -> Unit,
    onSaveDraft: (title: String, docType: String, editedDraftText: String) -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docTypes = listOf(
        "Police Complaint",
        "Consumer Complaint",
        "Legal Notice",
        "Reply Notice",
        "RTI Application",
        "Salary Demand",
        "Rental Agreement",
        "Demand Letter"
    )
    var selectedType by remember { mutableStateOf(docTypes.first()) }
    var jurisdiction by remember(defaultJurisdiction) { mutableStateOf(defaultJurisdiction) }
    var facts by remember { mutableStateOf("") }
    var editableDraftText by remember { mutableStateOf("") }
    var editableTitle by remember { mutableStateOf("") }

    LaunchedEffect(state) {
        if (state is UiState.Success) {
            editableDraftText = state.data.draftContent
            editableTitle = state.data.title
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Choose Draft Type", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        docTypes.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = jurisdiction,
                        onValueChange = { jurisdiction = it },
                        label = { Text("State / City Jurisdiction") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = facts,
                        onValueChange = { facts = it },
                        label = { Text("Purpose & Key Facts") },
                        placeholder = {
                            Text("Include names/roles, dates, amounts, and what relief you want...")
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_facts_input")
                    )

                    Button(
                        onClick = { onGenerateDraft(selectedType, facts, jurisdiction) },
                        enabled = facts.isNotBlank() && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_draft_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Legal Draft")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                item { NyayaSkeletonCard(stageLabel = stageLabel) }
            }
            is UiState.Error -> {
                item {
                    NyayaErrorCard(
                        message = state.message,
                        onRetry = { onGenerateDraft(selectedType, facts, jurisdiction) }
                    )
                }
            }
            is UiState.Success -> {
                val res = state.data
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                                StatusBadge(text = "DRAFT ONLY", urgent = true)
                                Text(res.jurisdiction, style = MaterialTheme.typography.labelMedium)
                            }
                            Text(res.advocateReviewNotice, style = MaterialTheme.typography.bodySmall)

                            OutlinedTextField(
                                value = editableTitle,
                                onValueChange = { editableTitle = it },
                                label = { Text("Draft Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = editableDraftText,
                                onValueChange = { editableDraftText = it },
                                label = { Text("Editable Draft Content") },
                                minLines = 10,
                                maxLines = 20,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editable_draft_text")
                            )

                            BulletSection("Section-by-Section Explanation", res.paragraphExplanations)
                            if (res.filingOrSendingGuidance.isNotBlank()) {
                                Text("How to Send / File", style = MaterialTheme.typography.labelLarge)
                                Text(res.filingOrSendingGuidance, style = MaterialTheme.typography.bodySmall)
                            }

                            Button(
                                onClick = { onSaveDraft(editableTitle, res.documentType, editableDraftText) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_draft_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save Draft to My Matters")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            DocumentExporter.exportAndSharePdfAsync(
                                                context = context,
                                                title = editableTitle.ifBlank { res.title },
                                                subtitle = "${res.documentType} • ${res.jurisdiction}",
                                                bodyText = editableDraftText,
                                                isDraft = true
                                            ).onFailure { err ->
                                                onReportError(err.localizedMessage ?: "Unable to export PDF.")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export PDF")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            DocumentExporter.exportAndShareDocxAsync(
                                                context = context,
                                                title = editableTitle.ifBlank { res.title },
                                                bodyText = editableDraftText,
                                                isDraft = true
                                            ).onFailure { err ->
                                                onReportError(err.localizedMessage ?: "Unable to export DOCX.")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export DOCX")
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> {
                item {
                    LegalDisclaimerBanner(
                        text = "All generated templates are marked [DRAFT] and use placeholders for missing information. Review with a qualified advocate before signing or filing."
                    )
                }
            }
        }
    }
}

@Composable
fun UnderstandMyCaseScreen(
    state: UiState<CaseIntelligenceReport>,
    stageLabel: String = "",
    onAnalyzeCase: (String) -> Unit,
    onSaveAsMatter: (CaseIntelligenceReport, String) -> Unit,
    onAskAi: (String) -> Unit
) {
    var disputeFacts by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Understand My Case", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Get an objective breakdown of your dispute: strengths, weaknesses, missing proof, possible counterarguments, and legal remedies — without invented win percentages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = disputeFacts,
                        onValueChange = { disputeFacts = it },
                        placeholder = {
                            Text("Share what happened, key dates, what proof you have, and what the other side claims...")
                        },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("case_intel_input")
                    )
                    Button(
                        onClick = { onAnalyzeCase(disputeFacts) },
                        enabled = disputeFacts.isNotBlank() && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("analyze_case_button")
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Build Case Intelligence Report")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                item { NyayaSkeletonCard(stageLabel = stageLabel) }
                item { NyayaSkeletonCard() }
            }
            is UiState.Error -> {
                item {
                    NyayaErrorCard(
                        message = state.message,
                        onRetry = { onAnalyzeCase(disputeFacts) }
                    )
                }
            }
            is UiState.Success -> {
                val report = state.data
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                                Text(report.matterTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                StatusBadge(text = report.category)
                            }
                            Text(report.natureOfDispute, style = MaterialTheme.typography.bodyMedium)
                            Text("Parties: ${report.partiesInvolved}", style = MaterialTheme.typography.bodySmall)
                            Text("Applicable Framework: ${report.applicableFramework}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

                            HorizontalDivider()
                            BulletSection("Timeline Summary", report.timelineSummary)
                            BulletSection("Strengths", report.strengths)
                            BulletSection("Weaknesses & Vulnerabilities", report.weaknesses)
                            BulletSection("Missing Evidence to Collect", report.missingEvidence)
                            BulletSection("Potential Arguments", report.potentialArguments)
                            BulletSection("Likely Counterarguments", report.potentialCounterarguments)
                            BulletSection("Possible Legal Remedies", report.possibleRemedies)
                            if (report.proceduralConsiderations.isNotBlank()) {
                                Text("Procedural Considerations", style = MaterialTheme.typography.labelLarge)
                                Text(report.proceduralConsiderations, style = MaterialTheme.typography.bodySmall)
                            }
                            BulletSection("Recommended Next Steps", report.nextSteps)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onSaveAsMatter(report, disputeFacts) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_case_to_matters_button")
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save to My Matters")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onAskAi("Based on my case '${report.matterTitle}' (${report.applicableFramework}), help me prepare for the next steps.")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Discuss in Chat")
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> {
                item { LegalDisclaimerBanner() }
            }
        }
    }
}

@Composable
private fun BulletSection(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        items.forEach { entry ->
            Text("• $entry", style = MaterialTheme.typography.bodySmall)
        }
    }
}
