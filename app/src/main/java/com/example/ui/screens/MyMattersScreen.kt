package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CourtLevel
import com.example.model.DocumentKind
import com.example.model.LegalBookmark
import com.example.model.LegalDocumentRecord
import com.example.model.LegalMatter
import com.example.model.LegalReminder
import com.example.model.MatterStatus
import com.example.model.ReminderSource
import com.example.model.TrackedCase
import com.example.model.UiState
import com.example.ui.components.NyayaEmptyState
import com.example.ui.components.NyayaErrorCard
import com.example.ui.components.NyayaSkeletonCard
import com.example.ui.components.OfficialSourceChip
import com.example.ui.components.StatusBadge
import com.example.util.DocumentExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyMattersScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    mattersState: UiState<List<LegalMatter>>,
    trackedCasesState: UiState<List<TrackedCase>>,
    documentsState: UiState<List<LegalDocumentRecord>>,
    remindersState: UiState<List<LegalReminder>>,
    bookmarksState: UiState<List<LegalBookmark>>,
    onCreateMatter: (title: String, category: String, description: String, parties: String, evidenceItems: List<String>) -> Unit,
    onUpdateMatter: (matter: LegalMatter, newStatus: MatterStatus, notes: String, newTimelineEvent: String?, updatedChecklist: List<String>?) -> Unit,
    onDeleteMatter: (String) -> Unit,
    onAddTrackedCase: (
        cnrNumber: String,
        caseNumber: String,
        caseTitle: String,
        courtName: String,
        courtLevel: CourtLevel,
        petitioner: String,
        respondent: String,
        nextHearingDate: String,
        currentStatus: String,
        availableOrdersSummary: String
    ) -> Unit,
    onUpdateTrackedCase: (
        trackedCase: TrackedCase,
        newHearingDate: String,
        newStatus: String,
        newStage: String,
        newOrdersSummary: String
    ) -> Unit,
    onDeleteTrackedCase: (String) -> Unit,
    onUpdateSavedDraft: (docId: String, title: String, draftText: String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onAddReminder: (title: String, dueDate: String, notes: String) -> Unit,
    onToggleReminder: (LegalReminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val tabs = listOf("Matters", "Court Tracker", "Docs & Drafts", "Saved & Alerts")
    var searchQuery by remember { mutableStateOf("") }

    var showNewMatterDialog by remember { mutableStateOf(false) }
    var editingMatter by remember { mutableStateOf<LegalMatter?>(null) }
    var showNewCaseDialog by remember { mutableStateOf(false) }
    var updatingTrackedCase by remember { mutableStateOf<TrackedCase?>(null) }
    var viewingDocument by remember { mutableStateOf<LegalDocumentRecord?>(null) }
    var showNewReminderDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            when (selectedTab) {
                0 -> FloatingActionButton(
                    onClick = { showNewMatterDialog = true },
                    modifier = Modifier.testTag("add_matter_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Legal Matter")
                }
                1 -> FloatingActionButton(
                    onClick = { showNewCaseDialog = true },
                    modifier = Modifier.testTag("add_tracked_case_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Track New Court Case")
                }
                3 -> FloatingActionButton(
                    onClick = { showNewReminderDialog = true },
                    modifier = Modifier.testTag("add_reminder_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Reminder")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${tabs.getOrElse(selectedTab) { "items" }}...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            when (selectedTab) {
                0 -> MattersTabContent(
                    state = mattersState,
                    searchQuery = searchQuery,
                    onOpenMatter = { editingMatter = it },
                    onDeleteMatter = onDeleteMatter,
                    onCreateClick = { showNewMatterDialog = true }
                )
                1 -> CourtTrackerTabContent(
                    state = trackedCasesState,
                    searchQuery = searchQuery,
                    onAddCaseClick = { showNewCaseDialog = true },
                    onUpdateCaseClick = { updatingTrackedCase = it },
                    onDeleteCase = onDeleteTrackedCase
                )
                2 -> DocsAndDraftsTabContent(
                    state = documentsState,
                    searchQuery = searchQuery,
                    onOpenDoc = { viewingDocument = it },
                    onDeleteDoc = onDeleteDocument,
                    onReportError = onReportError
                )
                else -> SavedAndAlertsTabContent(
                    remindersState = remindersState,
                    bookmarksState = bookmarksState,
                    searchQuery = searchQuery,
                    onAddReminderClick = { showNewReminderDialog = true },
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder,
                    onDeleteBookmark = onDeleteBookmark
                )
            }
        }
    }

    if (showNewMatterDialog) {
        NewMatterDialog(
            onDismiss = { showNewMatterDialog = false },
            onConfirm = { title, cat, desc, parties, evList ->
                onCreateMatter(title, cat, desc, parties, evList)
                showNewMatterDialog = false
            }
        )
    }

    editingMatter?.let { matter ->
        MatterDetailDialog(
            matter = matter,
            onDismiss = { editingMatter = null },
            onSave = { newStatus, notes, timelineEvent, checklist ->
                onUpdateMatter(matter, newStatus, notes, timelineEvent, checklist)
                editingMatter = null
            }
        )
    }

    if (showNewCaseDialog) {
        NewTrackedCaseDialog(
            onDismiss = { showNewCaseDialog = false },
            onConfirm = { cnr, caseNo, title, court, level, pet, resp, hearing, status, orders ->
                onAddTrackedCase(cnr, caseNo, title, court, level, pet, resp, hearing, status, orders)
                showNewCaseDialog = false
            }
        )
    }

    updatingTrackedCase?.let { tc ->
        UpdateTrackedCaseDialog(
            trackedCase = tc,
            onDismiss = { updatingTrackedCase = null },
            onConfirm = { nextHearing, status, stage, orders ->
                onUpdateTrackedCase(tc, nextHearing, status, stage, orders)
                updatingTrackedCase = null
            }
        )
    }

    viewingDocument?.let { doc ->
        DocumentRecordDialog(
            doc = doc,
            onDismiss = { viewingDocument = null },
            onSaveDraftChanges = { title, text ->
                onUpdateSavedDraft(doc.id, title, text)
                viewingDocument = null
            }
        )
    }

    if (showNewReminderDialog) {
        NewReminderDialog(
            onDismiss = { showNewReminderDialog = false },
            onConfirm = { title, due, notes ->
                onAddReminder(title, due, notes)
                showNewReminderDialog = false
            }
        )
    }
}

@Composable
private fun MattersTabContent(
    state: UiState<List<LegalMatter>>,
    searchQuery: String,
    onOpenMatter: (LegalMatter) -> Unit,
    onDeleteMatter: (String) -> Unit,
    onCreateClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (state) {
            is UiState.Loading -> {
                item { NyayaSkeletonCard() }
                item { NyayaSkeletonCard() }
            }
            is UiState.Error -> item { NyayaErrorCard(message = state.message) }
            is UiState.Success -> {
                val filtered = state.data.filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.category.contains(searchQuery, ignoreCase = true) ||
                        it.description.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item {
                        NyayaEmptyState(
                            title = "No Legal Matters Saved",
                            subtitle = "Save consultations, Case Intelligence dossiers, or add a matter manually to track progress and timelines.",
                            actionLabel = "Add Legal Matter",
                            onAction = onCreateClick
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { matter ->
                        Card(
                            onClick = { onOpenMatter(matter) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(
                                        text = MatterStatus.fromCode(matter.status).label,
                                        urgent = matter.status == MatterStatus.CLOSED.name
                                    )
                                    IconButton(
                                        onClick = { onDeleteMatter(matter.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete matter ${matter.title}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(matter.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${matter.category} • ${matter.jurisdiction}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = matter.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (matter.evidenceChecklist.isNotEmpty()) {
                                    val doneCount = matter.evidenceChecklist.count { it.startsWith("[x]") }
                                    Text(
                                        text = "Evidence Checklist: $doneCount/${matter.evidenceChecklist.size} collected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> Unit
        }
    }
}

@Composable
private fun CourtTrackerTabContent(
    state: UiState<List<TrackedCase>>,
    searchQuery: String,
    onAddCaseClick: () -> Unit,
    onUpdateCaseClick: (TrackedCase) -> Unit,
    onDeleteCase: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Official Court Portals (Direct Verification)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Indian courts protect CNR/Case Search with official CAPTCHA portals and never allow automated scraping. Open the official portal below to verify hearings, then record verified updates here.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OfficialSourceChip("eCourts (District)", "https://services.ecourts.gov.in/")
                        OfficialSourceChip("High Courts / Madras HC", "https://hcservices.ecourts.gov.in/")
                        OfficialSourceChip("Supreme Court", "https://www.sci.gov.in/")
                        OfficialSourceChip("NJDG", "https://njdg.ecourts.gov.in/")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> item { NyayaSkeletonCard() }
            is UiState.Error -> item { NyayaErrorCard(message = state.message) }
            is UiState.Success -> {
                val filtered = state.data.filter {
                    searchQuery.isBlank() ||
                        it.caseTitle.contains(searchQuery, ignoreCase = true) ||
                        it.caseNumber.contains(searchQuery, ignoreCase = true) ||
                        (it.cnrNumber ?: "").contains(searchQuery, ignoreCase = true) ||
                        it.courtName.contains(searchQuery, ignoreCase = true) ||
                        (it.petitioner ?: "").contains(searchQuery, ignoreCase = true) ||
                        (it.respondent ?: "").contains(searchQuery, ignoreCase = true) ||
                        it.currentStatus.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item {
                        NyayaEmptyState(
                            title = "No Court Cases Tracked Yet",
                            subtitle = "Add your CNR number or Case Number to keep hearing dates, official links, and verified timeline changes organized in one place.",
                            actionLabel = "Track Court Case",
                            onAction = onAddCaseClick
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { tc ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(text = tc.currentStatus)
                                    IconButton(
                                        onClick = { onDeleteCase(tc.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete tracked case",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(tc.caseTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(tc.caseNumber)
                                        if (!tc.cnrNumber.isNullOrBlank()) append(" • CNR: ${tc.cnrNumber}")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${tc.courtName} (${CourtLevel.fromCode(tc.courtLevel).label})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!tc.nextHearingDate.isNullOrBlank()) {
                                    Text(
                                        text = "Next Hearing: ${tc.nextHearingDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (!tc.verificationNote.isNullOrBlank()) {
                                    Text(
                                        text = tc.verificationNote + if (!tc.lastVerifiedAtText.isNullOrBlank()) " (${tc.lastVerifiedAtText})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!tc.availableOrdersSummary.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Orders / Proceedings: ${tc.availableOrdersSummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                if (tc.timelineLogs.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text("Verified Timeline:", style = MaterialTheme.typography.labelMedium)
                                    tc.timelineLogs.takeLast(4).forEach { log ->
                                        Text("• $log", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OfficialSourceChip(label = "Verify Portal", url = tc.officialSourceUrl)
                                    OutlinedButton(
                                        onClick = { onUpdateCaseClick(tc) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Update Status")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> Unit
        }
    }
}

@Composable
private fun DocsAndDraftsTabContent(
    state: UiState<List<LegalDocumentRecord>>,
    searchQuery: String,
    onOpenDoc: (LegalDocumentRecord) -> Unit,
    onDeleteDoc: (String) -> Unit,
    onReportError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (state) {
            is UiState.Loading -> item { NyayaSkeletonCard() }
            is UiState.Error -> item { NyayaErrorCard(message = state.message) }
            is UiState.Success -> {
                val filtered = state.data.filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.documentType.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item {
                        NyayaEmptyState(
                            title = "No Saved Documents or Drafts",
                            subtitle = "Analyze an FIR/notice or generate a legal draft in Legal Help to save and export PDF/DOCX copies here."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { doc ->
                        val isDraft = doc.kind == DocumentKind.DRAFT.name
                        Card(
                            onClick = { onOpenDoc(doc) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(text = if (isDraft) "DRAFT" else "ANALYSIS", urgent = isDraft)
                                    IconButton(
                                        onClick = { onDeleteDoc(doc.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete document ${doc.title}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                                Text(doc.documentType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = doc.summary ?: doc.extractedOrDraftText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenDoc(doc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isDraft) "View / Edit" else "View Details")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                DocumentExporter.exportAndSharePdfAsync(
                                                    context = context,
                                                    title = doc.title,
                                                    subtitle = doc.documentType,
                                                    bodyText = doc.extractedOrDraftText,
                                                    isDraft = isDraft
                                                ).onFailure { err ->
                                                    onReportError(err.localizedMessage ?: "Unable to export PDF.")
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("PDF")
                                    }
                                    if (isDraft) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    DocumentExporter.exportAndShareDocxAsync(
                                                        context = context,
                                                        title = doc.title,
                                                        bodyText = doc.extractedOrDraftText,
                                                        isDraft = true
                                                    ).onFailure { err ->
                                                        onReportError(err.localizedMessage ?: "Unable to export DOCX.")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("DOCX")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> Unit
        }
    }
}

@Composable
private fun SavedAndAlertsTabContent(
    remindersState: UiState<List<LegalReminder>>,
    bookmarksState: UiState<List<LegalBookmark>>,
    searchQuery: String,
    onAddReminderClick: () -> Unit,
    onToggleReminder: (LegalReminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reminders & Court Case Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onAddReminderClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("+ Reminder") }
            }
        }

        when (remindersState) {
            is UiState.Loading -> item { NyayaSkeletonCard() }
            is UiState.Error -> item { NyayaErrorCard(message = remindersState.message) }
            is UiState.Success -> {
                val reminders = remindersState.data.filter {
                    searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
                }
                if (reminders.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No reminders or court updates yet.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(reminders, key = { "rem_${it.id}" }) { rem ->
                        val isCaseUpdate = rem.sourceType == ReminderSource.CASE_UPDATE.name
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rem.completed,
                                    onCheckedChange = { onToggleReminder(rem) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    StatusBadge(
                                        text = ReminderSource.fromCode(rem.sourceType).label,
                                        urgent = isCaseUpdate
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(rem.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Date: ${rem.dueDateText}" + if (!rem.notes.isNullOrBlank()) " • ${rem.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteReminder(rem.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete reminder",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> Unit
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Bookmarked Sections & Judgments", style = MaterialTheme.typography.titleMedium)
        }

        when (bookmarksState) {
            is UiState.Loading -> item { NyayaSkeletonCard() }
            is UiState.Error -> item { NyayaErrorCard(message = bookmarksState.message) }
            is UiState.Success -> {
                val bookmarks = bookmarksState.data.filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.citationOrAct.contains(searchQuery, ignoreCase = true)
                }
                if (bookmarks.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Bookmark statutory sections or court judgments from Legal Help to keep quick references here.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(bookmarks, key = { "bm_${it.id}" }) { bm ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(text = bm.bookmarkType)
                                    IconButton(
                                        onClick = { onDeleteBookmark(bm.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Remove bookmark",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(bm.title, style = MaterialTheme.typography.titleSmall)
                                Text(bm.citationOrAct, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text(bm.summary, style = MaterialTheme.typography.bodySmall)
                                OfficialSourceChip(label = "Open Official Source", url = bm.officialUrl)
                            }
                        }
                    }
                }
            }
            is UiState.Idle -> Unit
        }
    }
}

@Composable
private fun NewMatterDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, description: String, parties: String, evidenceItems: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Civil / Consumer") }
    var parties by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var initialEvidence by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Legal Matter") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Matter Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g., Tenancy, Salary, Cyber)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parties,
                    onValueChange = { parties = it },
                    label = { Text("Parties Involved (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = initialEvidence,
                    onValueChange = { initialEvidence = it },
                    label = { Text("Evidence Checklist Items (Comma-separated)") },
                    placeholder = { Text("Rental agreement, Bank receipt, Chat screenshots") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val items = initialEvidence.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onConfirm(title, category, description, parties, items)
                },
                enabled = title.isNotBlank() && description.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MatterDetailDialog(
    matter: LegalMatter,
    onDismiss: () -> Unit,
    onSave: (MatterStatus, String, String?, List<String>) -> Unit
) {
    val isClosed = matter.status == MatterStatus.CLOSED.name
    var status by remember { mutableStateOf(MatterStatus.fromCode(matter.status)) }
    var notes by remember { mutableStateOf(matter.personalNotes.orEmpty()) }
    var timelineEvent by remember { mutableStateOf("") }
    var checklist by remember(matter.id) { mutableStateOf(matter.evidenceChecklist) }
    var newEvidenceItem by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(matter.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isClosed) {
                    StatusBadge(text = "CLOSED (ARCHIVED — READ ONLY)", urgent = true)
                }
                Text(matter.description, style = MaterialTheme.typography.bodySmall)
                if (!matter.applicableLaws.isNullOrBlank()) {
                    Text("Laws: ${matter.applicableLaws}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                if (!matter.strengths.isNullOrBlank()) {
                    Text("Strengths:\n${matter.strengths}", style = MaterialTheme.typography.bodySmall)
                }
                if (!matter.weaknesses.isNullOrBlank()) {
                    Text("Weaknesses:\n${matter.weaknesses}", style = MaterialTheme.typography.bodySmall)
                }
                if (!matter.nextSteps.isNullOrBlank()) {
                    Text("Next Steps:\n${matter.nextSteps}", style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider()
                Text("Evidence Checklist:", style = MaterialTheme.typography.labelLarge)
                if (checklist.isEmpty()) {
                    Text(
                        text = "No evidence items tracked yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    checklist.forEachIndexed { idx, entry ->
                        val checked = entry.startsWith("[x]")
                        val labelText = entry.removePrefix("[x] ").removePrefix("[ ] ")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = checked,
                                enabled = !isClosed,
                                onCheckedChange = { nowChecked ->
                                    checklist = checklist.toMutableList().also { list ->
                                        list[idx] = if (nowChecked) "[x] $labelText" else "[ ] $labelText"
                                    }
                                }
                            )
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!isClosed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newEvidenceItem,
                            onValueChange = { newEvidenceItem = it },
                            label = { Text("Add Evidence Item") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (newEvidenceItem.isNotBlank()) {
                                    checklist = (checklist + "[ ] ${newEvidenceItem.trim()}").take(40)
                                    newEvidenceItem = ""
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text("Add") }
                    }
                }

                if (matter.timelineEntries.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Timeline:", style = MaterialTheme.typography.labelLarge)
                    matter.timelineEntries.forEach { t ->
                        Text("• $t", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (!isClosed) {
                    HorizontalDivider()
                    Text("Update Status", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MatterStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Personal Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = timelineEvent,
                        onValueChange = { timelineEvent = it },
                        label = { Text("Add Timeline Milestone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (!isClosed) {
                Button(onClick = { onSave(status, notes, timelineEvent.ifBlank { null }, checklist) }) {
                    Text(if (status == MatterStatus.CLOSED) "Close & Archive" else "Save Update")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun NewTrackedCaseDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, CourtLevel, String, String, String, String, String) -> Unit
) {
    var cnr by remember { mutableStateOf("") }
    var caseNo by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var courtName by remember { mutableStateOf("") }
    var courtLevel by remember { mutableStateOf(CourtLevel.DISTRICT) }
    var petitioner by remember { mutableStateOf("") }
    var respondent by remember { mutableStateOf("") }
    var nextHearing by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Pending Hearing") }
    var ordersSummary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track Court Case") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CourtLevel.entries.forEach { level ->
                        FilterChip(
                            selected = courtLevel == level,
                            onClick = { courtLevel = level },
                            label = { Text(level.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Case Title * (e.g., Ramesh v. ABC Ltd)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cnr,
                    onValueChange = { cnr = it.uppercase() },
                    label = { Text("16-Digit CNR Number (Optional)") },
                    supportingText = { Text("Format: 16 alphanumeric chars (e.g., TNCH010012342025)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caseNo,
                    onValueChange = { caseNo = it },
                    label = { Text("Case Number * (e.g., OS/245/2025)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = courtName,
                    onValueChange = { courtName = it },
                    label = { Text("Court Name * (e.g., City Civil Court, Chennai)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = petitioner,
                    onValueChange = { petitioner = it },
                    label = { Text("Petitioner / Complainant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = respondent,
                    onValueChange = { respondent = it },
                    label = { Text("Respondent / Opposite Party") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextHearing,
                    onValueChange = { nextHearing = it },
                    label = { Text("Next Hearing Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = { Text("Current Verified Status") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ordersSummary,
                    onValueChange = { ordersSummary = it },
                    label = { Text("Latest Order / Proceedings Summary (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(cnr, caseNo, title, courtName, courtLevel, petitioner, respondent, nextHearing, status, ordersSummary)
                },
                enabled = title.isNotBlank() && (caseNo.isNotBlank() || cnr.isNotBlank()) && courtName.isNotBlank()
            ) { Text("Save Case") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun UpdateTrackedCaseDialog(
    trackedCase: TrackedCase,
    onDismiss: () -> Unit,
    onConfirm: (nextHearing: String, status: String, stage: String, ordersSummary: String) -> Unit
) {
    var nextHearing by remember { mutableStateOf(trackedCase.nextHearingDate.orEmpty()) }
    var status by remember { mutableStateOf(trackedCase.currentStatus) }
    var stage by remember { mutableStateOf(trackedCase.currentStage.orEmpty()) }
    var ordersSummary by remember { mutableStateOf(trackedCase.availableOrdersSummary.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Portal-Verified Status") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Check the official portal below first, then record verified changes here. NYAYA logs a timestamped Previous -> New diff and creates a Case Update alert.",
                    style = MaterialTheme.typography.bodySmall
                )
                OfficialSourceChip(label = "Open Official Portal", url = trackedCase.officialSourceUrl)
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = { Text("Verified Status") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextHearing,
                    onValueChange = { nextHearing = it },
                    label = { Text("Next Hearing Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stage,
                    onValueChange = { stage = it },
                    label = { Text("Current Case Stage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ordersSummary,
                    onValueChange = { ordersSummary = it },
                    label = { Text("Available Orders / Daily Order Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nextHearing, status, stage, ordersSummary) },
                enabled = status.isNotBlank()
            ) { Text("Record Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DocumentRecordDialog(
    doc: LegalDocumentRecord,
    onDismiss: () -> Unit,
    onSaveDraftChanges: (String, String) -> Unit
) {
    val isDraft = doc.kind == DocumentKind.DRAFT.name
    var title by remember { mutableStateOf(doc.title) }
    var body by remember { mutableStateOf(doc.extractedOrDraftText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isDraft) "Edit Saved Draft" else doc.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isDraft) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Draft Text") },
                        minLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    if (!doc.summary.isNullOrBlank()) {
                        Text("Summary:\n${doc.summary}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!doc.identifiedSections.isNullOrBlank()) {
                        Text("Sections:\n${doc.identifiedSections}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!doc.risksAndDeadlines.isNullOrBlank()) {
                        Text("Risks & Deadlines:\n${doc.risksAndDeadlines}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!doc.questionsForAdvocate.isNullOrBlank()) {
                        Text("Questions for Advocate:\n${doc.questionsForAdvocate}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (isDraft) {
                Button(onClick = { onSaveDraftChanges(title, body) }) { Text("Save Changes") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun NewReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, dueDate: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Legal Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (e.g., 2026-05-15)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, dueDate, notes) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
