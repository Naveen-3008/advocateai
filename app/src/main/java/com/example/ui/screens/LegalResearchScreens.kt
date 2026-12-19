package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LegalKnowledgeCatalog
import com.example.model.IpcBnsComparisonResult
import com.example.model.JudgmentItem
import com.example.model.JudgmentResearchResult
import com.example.model.SectionCandidate
import com.example.model.SectionIdentificationResult
import com.example.model.UiState
import com.example.ui.components.GroundedSourcesStrip
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.NyayaErrorCard
import com.example.ui.components.NyayaSkeletonCard
import com.example.ui.components.OfficialSourceChip
import com.example.ui.components.StatusBadge

@Composable
fun SectionFinderScreen(
    state: UiState<SectionIdentificationResult>,
    stageLabel: String = "",
    onFindSections: (incident: String, dateNote: String) -> Unit,
    onBookmarkSection: (SectionCandidate) -> Unit,
    onAskAi: (String) -> Unit
) {
    var incidentText by remember { mutableStateOf("") }
    var dateOption by remember { mutableStateOf("On or after 1 July 2024 (BNS / BNSS / BSA)") }
    val timingOptions = listOf(
        "On or after 1 July 2024 (BNS / BNSS / BSA)",
        "Before 1 July 2024 (IPC / CrPC / IEA)",
        "Ongoing / Unsure of exact date"
    )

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
                    Text(
                        text = "Describe what happened",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "NYAYA AI distinguishes civil/employment/tenancy disputes from criminal offences and accounts for India's 1 July 2024 IPC-to-BNS transition.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = incidentText,
                        onValueChange = { incidentText = it },
                        placeholder = {
                            Text("Example: Someone took Rs. 45,000 promising a job via UPI and blocked my number...")
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_incident_input")
                    )

                    Text(
                        text = "When did the incident occur?",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timingOptions.forEach { option ->
                            FilterChip(
                                selected = dateOption == option,
                                onClick = { dateOption = option },
                                label = { Text(option, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Button(
                        onClick = { onFindSections(incidentText, dateOption) },
                        enabled = incidentText.isNotBlank() && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("find_sections_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Identify Applicable Sections")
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
                        onRetry = { onFindSections(incidentText, dateOption) }
                    )
                }
            }
            is UiState.Success -> {
                val res = state.data
                item {
                    GroundedSourcesStrip(
                        status = res.verificationStatus,
                        sources = res.groundedSources
                    )
                }
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Incident Overview", style = MaterialTheme.typography.titleSmall)
                            Text(res.incidentSummary, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider()
                            Text("Civil vs. Criminal Analysis", style = MaterialTheme.typography.titleSmall)
                            Text(res.civilVsCriminalNote, style = MaterialTheme.typography.bodyMedium)
                            if (res.complaintProcedure.isNotBlank()) {
                                HorizontalDivider()
                                Text("Where & How to Proceed", style = MaterialTheme.typography.titleSmall)
                                Text(res.complaintProcedure, style = MaterialTheme.typography.bodySmall)
                            }
                            if (res.clarifyingQuestions.isNotEmpty()) {
                                HorizontalDivider()
                                Text("Facts That Change Section Selection", style = MaterialTheme.typography.titleSmall)
                                res.clarifyingQuestions.forEach { q ->
                                    Text("• $q", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                items(res.sections) { candidate ->
                    SectionCandidateCard(
                        candidate = candidate,
                        onBookmark = { onBookmarkSection(candidate) },
                        onAskAi = {
                            onAskAi("Explain ${candidate.actName} Section ${candidate.sectionNumber} (${candidate.officialHeading}) for my situation.")
                        }
                    )
                }

                item {
                    LegalDisclaimerBanner(text = res.disclaimer)
                }
            }
            is UiState.Idle -> {
                item {
                    LegalDisclaimerBanner()
                }
            }
        }
    }
}

@Composable
private fun SectionCandidateCard(
    candidate: SectionCandidate,
    onBookmark: () -> Unit,
    onAskAi: () -> Unit
) {
    val isUrgentOrPrimary = candidate.category.equals("PRIMARY", ignoreCase = true)
    val isUnverified = candidate.verificationLabel.contains("UNVERIFIED", ignoreCase = true)
    var detailsExpanded by remember { mutableStateOf(isUrgentOrPrimary) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isUrgentOrPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusBadge(
                        text = candidate.category.replace("_", " "),
                        urgent = candidate.category == "UNLIKELY"
                    )
                    if (isUnverified) {
                        StatusBadge(text = "VERIFY WORDING", urgent = true)
                    }
                }
                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "Bookmark ${candidate.actName} Section ${candidate.sectionNumber}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "${candidate.actName} — Section ${candidate.sectionNumber}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = candidate.officialHeading,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = candidate.simpleExplanation,
                style = MaterialTheme.typography.bodyMedium
            )
            if (candidate.whyItApplies.isNotBlank() && candidate.whyItApplies != candidate.simpleExplanation) {
                Text(
                    text = "Why it applies: ${candidate.whyItApplies}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            TextButton(
                onClick = { detailsExpanded = !detailsExpanded },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (detailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (detailsExpanded) "Hide Statutory Details" else "View Ingredients, Proof & Trial Details")
            }

            if (detailsExpanded) {
                if (candidate.verifiedSummary.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Statutory Scope: ${candidate.verifiedSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (candidate.essentialIngredients.isNotEmpty()) {
                    Text("Essential Legal Ingredients:", style = MaterialTheme.typography.labelLarge)
                    candidate.essentialIngredients.forEach { ing ->
                        Text("• $ing", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (candidate.factsRequired.isNotEmpty()) {
                    Text("Facts Needed to Apply:", style = MaterialTheme.typography.labelLarge)
                    candidate.factsRequired.forEach { fact ->
                        Text("• $fact", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (candidate.relevantEvidence.isNotEmpty()) {
                    Text("Supporting Evidence:", style = MaterialTheme.typography.labelLarge)
                    candidate.relevantEvidence.forEach { ev ->
                        Text("• $ev", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Punishment / Remedy: ${candidate.punishment}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cognizable: ${candidate.cognizableStatus} • Bailable: ${candidate.bailableStatus}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Forum / Trial Court: ${candidate.trialCourt}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Procedure: ${candidate.proceduralProvision}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (candidate.relatedJudgments.isNotEmpty()) {
                    Text("Related Precedents:", style = MaterialTheme.typography.labelLarge)
                    candidate.relatedJudgments.forEach { j ->
                        Text("• $j", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OfficialSourceChip(
                    label = "India Code",
                    url = candidate.officialSourceUrl.ifBlank { "https://www.indiacode.nic.in/" }
                )
                OutlinedButton(
                    onClick = onAskAi,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Ask NYAYA")
                }
            }
        }
    }
}

@Composable
fun IpcBnsComparisonScreen(
    state: UiState<IpcBnsComparisonResult>,
    stageLabel: String = "",
    onCompare: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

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
                    Text("IPC 1860 to BNS 2023 Comparison", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Enter an IPC section (e.g., IPC 420), a BNS section (e.g., BNS 318), or an offence name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("e.g., IPC 420, IPC 498A, BNS 303, Defamation") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ipc_bns_input")
                    )
                    Button(
                        onClick = { onCompare(query) },
                        enabled = query.isNotBlank() && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("compare_ipc_bns_button")
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Compare IPC vs BNS")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegalKnowledgeCatalog.ipcBnsQuickPairs.forEach { pair ->
                    AssistChip(
                        onClick = {
                            query = pair.ipc
                            onCompare("${pair.ipc} (${pair.topic})")
                        },
                        label = { Text("${pair.ipc} -> ${pair.bns}") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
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
                        onRetry = { onCompare(query) }
                    )
                }
            }
            is UiState.Success -> {
                val res = state.data
                item {
                    GroundedSourcesStrip(
                        status = res.verificationStatus,
                        sources = res.groundedSources
                    )
                }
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
                                    text = "Statutory Mapping Result",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(
                                    text = if (res.hasDirectEquivalent) "MAPPED" else "NO DIRECT 1:1",
                                    urgent = !res.hasDirectEquivalent
                                )
                            }

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val sideBySide = maxWidth >= 540.dp
                                if (sideBySide) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OldLawBox(res, Modifier.weight(1f).fillMaxHeight())
                                        NewLawBox(res, Modifier.weight(1f).fillMaxHeight())
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OldLawBox(res, Modifier.fillMaxWidth())
                                        NewLawBox(res, Modifier.fillMaxWidth())
                                    }
                                }
                            }

                            if (res.keyDifferences.isNotEmpty()) {
                                Text("Key Substantive Differences:", style = MaterialTheme.typography.labelLarge)
                                res.keyDifferences.forEach { diff ->
                                    Text("• $diff", style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Text("Punishment Comparison:", style = MaterialTheme.typography.labelLarge)
                            Text(res.punishmentComparison, style = MaterialTheme.typography.bodySmall)

                            Text("1 July 2024 Commencement & Transition:", style = MaterialTheme.typography.labelLarge)
                            Text(res.commencementAndTransitionNote, style = MaterialTheme.typography.bodySmall)

                            OfficialSourceChip(
                                label = "NCRB Sankalan Official Portal",
                                url = res.officialReferenceUrl.ifBlank {
                                    "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
                                }
                            )
                        }
                    }
                }
            }
            is UiState.Idle -> {
                item {
                    Text(
                        text = "Common Criminal Code Transitions",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(LegalKnowledgeCatalog.ipcBnsQuickPairs) { pair ->
                    Card(
                        onClick = {
                            query = pair.ipc
                            onCompare("${pair.ipc} (${pair.topic})")
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${pair.ipc}  ->  ${pair.bns} (${pair.topic})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(pair.changeSummary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OldLawBox(res: IpcBnsComparisonResult, modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Old Law: ${res.ipcSection} — ${res.ipcHeading}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(res.ipcWordingSummary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun NewLawBox(res: IpcBnsComparisonResult, modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "New Law: ${res.bnsSection} — ${res.bnsHeading}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(res.bnsWordingSummary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun JudgmentResearchScreen(
    state: UiState<JudgmentResearchResult>,
    stageLabel: String = "",
    onSearchJudgments: (query: String, courtFilter: String) -> Unit,
    onBookmarkJudgment: (JudgmentItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var courtFilter by remember { mutableStateOf("All Indian Courts") }
    val courts = listOf(
        "All Indian Courts",
        "Supreme Court of India",
        "High Courts (incl. Madras HC)",
        "District & Consumer Tribunals"
    )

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
                    Text("Indian Court Judgment Research", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Search landmark precedents by legal issue, section, or case name. NYAYA never fabricates citations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("e.g., Zero FIR Lalita Kumari, Cheque bounce notice 138 NI Act, Anticipatory bail...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("judgment_query_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        courts.forEach { court ->
                            FilterChip(
                                selected = courtFilter == court,
                                onClick = { courtFilter = court },
                                label = { Text(court, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Button(
                        onClick = { onSearchJudgments(query, courtFilter) },
                        enabled = query.isNotBlank() && state !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("search_judgments_button")
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Search Precedents")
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
                        onRetry = { onSearchJudgments(query, courtFilter) }
                    )
                }
            }
            is UiState.Success -> {
                val res = state.data
                item {
                    GroundedSourcesStrip(
                        status = res.verificationStatus,
                        sources = res.groundedSources
                    )
                }
                item {
                    LegalDisclaimerBanner(text = "${res.querySummary}\n${res.verificationNote}")
                }
                items(res.judgments) { judgment ->
                    val needsVerify = judgment.verificationLabel.contains("VERIFY", ignoreCase = true)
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
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    StatusBadge(text = judgment.court.ifBlank { "Court" })
                                    if (needsVerify) {
                                        StatusBadge(text = "VERIFY TEXT", urgent = true)
                                    }
                                }
                                IconButton(
                                    onClick = { onBookmarkJudgment(judgment) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkAdd,
                                        contentDescription = "Bookmark ${judgment.caseName}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(judgment.caseName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${judgment.decisionDate} • ${judgment.citation}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text("Legal Question: ${judgment.legalQuestion}", style = MaterialTheme.typography.bodySmall)
                            Text(judgment.summary, style = MaterialTheme.typography.bodyMedium)
                            if (judgment.keyParagraphs.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Key Reasoning: ${judgment.keyParagraphs}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (judgment.legalPrinciples.isNotEmpty()) {
                                Text("Legal Principles:", style = MaterialTheme.typography.labelLarge)
                                judgment.legalPrinciples.forEach { p ->
                                    Text("• $p", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                text = "Relevance: ${judgment.relevanceType} • Precedent Status: ${judgment.statusNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OfficialSourceChip(
                                label = "Verify on Official Court Portal",
                                url = judgment.officialUrl.ifBlank { "https://judgments.ecourts.gov.in/" }
                            )
                        }
                    }
                }
            }
            is UiState.Idle -> {
                item {
                    LegalDisclaimerBanner(
                        text = "Tip: Always verify the full judgment copy on sci.gov.in or judgments.ecourts.gov.in before citing in court filings."
                    )
                }
            }
        }
    }
}
