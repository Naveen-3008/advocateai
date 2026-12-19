package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LegalKnowledgeCatalog
import com.example.model.RightsScenario
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.OfficialSourceChip
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadge

enum class LegalHelpToolRoute {
    HUB,
    SECTION_FINDER,
    IPC_BNS,
    JUDGMENTS,
    DOCUMENT_ANALYZER,
    DOCUMENT_GENERATOR,
    UNDERSTAND_CASE,
    KNOW_YOUR_RIGHTS,
    KNOWLEDGE_AND_TN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalHelpHubScreen(
    activeTool: LegalHelpToolRoute,
    onSelectTool: (LegalHelpToolRoute) -> Unit,
    onAskAiWithPrompt: (String) -> Unit,
    sectionFinderContent: @Composable () -> Unit,
    ipcBnsContent: @Composable () -> Unit,
    judgmentsContent: @Composable () -> Unit,
    docAnalyzerContent: @Composable () -> Unit,
    docGeneratorContent: @Composable () -> Unit,
    understandCaseContent: @Composable () -> Unit
) {
    if (activeTool != LegalHelpToolRoute.HUB) {
        BackHandler { onSelectTool(LegalHelpToolRoute.HUB) }
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Text(
                        text = when (activeTool) {
                            LegalHelpToolRoute.SECTION_FINDER -> "Find Legal Sections"
                            LegalHelpToolRoute.IPC_BNS -> "IPC to BNS Comparison"
                            LegalHelpToolRoute.JUDGMENTS -> "Court Judgment Research"
                            LegalHelpToolRoute.DOCUMENT_ANALYZER -> "Document & FIR Analyzer"
                            LegalHelpToolRoute.DOCUMENT_GENERATOR -> "Legal Document Generator"
                            LegalHelpToolRoute.UNDERSTAND_CASE -> "Understand My Case"
                            LegalHelpToolRoute.KNOW_YOUR_RIGHTS -> "Know Your Rights"
                            LegalHelpToolRoute.KNOWLEDGE_AND_TN -> "Indian Laws & Tamil Nadu"
                            LegalHelpToolRoute.HUB -> "Legal Help"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onSelectTool(LegalHelpToolRoute.HUB) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Legal Help hub"
                        )
                    }
                }
            )
            when (activeTool) {
                LegalHelpToolRoute.SECTION_FINDER -> sectionFinderContent()
                LegalHelpToolRoute.IPC_BNS -> ipcBnsContent()
                LegalHelpToolRoute.JUDGMENTS -> judgmentsContent()
                LegalHelpToolRoute.DOCUMENT_ANALYZER -> docAnalyzerContent()
                LegalHelpToolRoute.DOCUMENT_GENERATOR -> docGeneratorContent()
                LegalHelpToolRoute.UNDERSTAND_CASE -> understandCaseContent()
                LegalHelpToolRoute.KNOW_YOUR_RIGHTS -> KnowYourRightsScreen(onAskAiWithPrompt)
                LegalHelpToolRoute.KNOWLEDGE_AND_TN -> IndianLawsAndTamilNaduScreen()
                LegalHelpToolRoute.HUB -> Unit
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Legal Help & Research Engines",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Specialized Indian law tools — simple to use, grounded in statutory law and official portals.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val tools = listOf(
            Triple(
                LegalHelpToolRoute.SECTION_FINDER,
                "Find Applicable Legal Sections" to "Describe an incident in plain words to see potential BNS/IPC, civil, or special law provisions.",
                Icons.Filled.Search
            ),
            Triple(
                LegalHelpToolRoute.IPC_BNS,
                "IPC to BNS Comparison Engine" to "Compare repealed IPC 1860 sections with Bharatiya Nyaya Sanhita (BNS), 2023 & transitional rules.",
                Icons.Filled.CompareArrows
            ),
            Triple(
                LegalHelpToolRoute.JUDGMENTS,
                "Court Judgment Research" to "Search Supreme Court, High Court, and District Court precedents with principles and official links.",
                Icons.Filled.Gavel
            ),
            Triple(
                LegalHelpToolRoute.DOCUMENT_ANALYZER,
                "FIR, Charge Sheet & Document Analyzer" to "Upload PDF, DOCX, TXT, or scanned images to decode sections, obligations, risks & deadlines.",
                Icons.Filled.Description
            ),
            Triple(
                LegalHelpToolRoute.DOCUMENT_GENERATOR,
                "Legal Document Generator" to "Draft complaints, legal notices, RTI applications, salary demands & agreements with PDF/DOCX export.",
                Icons.Filled.Edit
            ),
            Triple(
                LegalHelpToolRoute.UNDERSTAND_CASE,
                "Understand My Case (Intelligence)" to "Analyze dispute strengths, weaknesses, missing evidence, remedies & save a structured dossier.",
                Icons.Filled.Psychology
            ),
            Triple(
                LegalHelpToolRoute.KNOW_YOUR_RIGHTS,
                "Know Your Rights Checker" to "Guided everyday citizen rights for police complaints, cyber fraud, salary, tenancy & safety.",
                Icons.Filled.Shield
            ),
            Triple(
                LegalHelpToolRoute.KNOWLEDGE_AND_TN,
                "Indian Laws & Tamil Nadu Support" to "Constitution, BNS/BNSS/BSA, Tamil Nadu Acts, TNSLSA legal aid & verified government portals.",
                Icons.Filled.MenuBook
            )
        )

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 600.dp
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (twoColumns) {
                        tools.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { (route, copy, icon) ->
                                    ToolHubCard(
                                        title = copy.first,
                                        subtitle = copy.second,
                                        icon = icon,
                                        testTag = "tool_${route.name.lowercase()}",
                                        onClick = { onSelectTool(route) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        tools.forEach { (route, copy, icon) ->
                            ToolHubCard(
                                title = copy.first,
                                subtitle = copy.second,
                                icon = icon,
                                testTag = "tool_${route.name.lowercase()}",
                                onClick = { onSelectTool(route) }
                            )
                        }
                    }
                }
            }
        }

        item {
            LegalDisclaimerBanner()
        }
    }
}

@Composable
private fun ToolHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun KnowYourRightsScreen(
    onAskAiWithPrompt: (String) -> Unit
) {
    var expandedId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Emergency Helplines: Police 112 • Cyber Fraud 1930 • Women Helpline 181 • Free Legal Aid (NALSA) 15100",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        items(LegalKnowledgeCatalog.rightsScenarios, key = { it.id }) { scenario: RightsScenario ->
            val expanded = expandedId == scenario.id
            Card(
                onClick = { expandedId = if (expanded) null else scenario.id },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (scenario.isUrgentSafety) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(scenario.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                scenario.tamilTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (scenario.isUrgentSafety) {
                            StatusBadge(text = "URGENT", urgent = true)
                        }
                    }
                    Text(
                        text = scenario.quickSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (expanded) {
                        Text("Your Key Rights:", style = MaterialTheme.typography.titleSmall)
                        scenario.keyRights.forEach { right ->
                            Text("• $right", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Applicable Laws:", style = MaterialTheme.typography.titleSmall)
                        scenario.applicableLaws.forEach { law ->
                            Text("• $law", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Immediate Steps:", style = MaterialTheme.typography.titleSmall)
                        scenario.immediateSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = scenario.helplineOrAuthority,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OfficialSourceChip(label = "Official Portal", url = scenario.officialUrl)
                            Button(
                                onClick = {
                                    onAskAiWithPrompt("Guide me step-by-step on my rights regarding: ${scenario.title}")
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Ask NYAYA")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IndianLawsAndTamilNaduScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(title = "Tamil Nadu & Central Legal Portals")
        }
        items(LegalKnowledgeCatalog.officialPortals) { portal ->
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
                        Text(portal.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusBadge(text = portal.category)
                    }
                    Text(
                        portal.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OfficialSourceChip(label = "Open ${portal.category} Portal", url = portal.url)
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionHeaderRow(title = "Core Indian & Tamil Nadu Legislation")
        }

        items(LegalKnowledgeCatalog.coreActs, key = { it.id }) { act ->
            Card(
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(act.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusBadge(text = act.domain)
                    }
                    Text(act.summary, style = MaterialTheme.typography.bodyMedium)
                    act.keySections.forEach { sec ->
                        Text("• $sec", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = act.commencementNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OfficialSourceChip(label = "Verify on Official Site", url = act.officialUrl)
                }
            }
        }
    }
}
