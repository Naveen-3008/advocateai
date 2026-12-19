package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.AiPerformanceSummary
import com.example.model.NyayaLanguage
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.LegalDisclaimerBanner
import com.example.ui.components.NyayaLanguageBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ThemePreference
import com.example.util.DocumentExporter
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    displayName: String,
    email: String?,
    themePreference: ThemePreference,
    selectedLanguage: NyayaLanguage,
    userProfileState: UiState<UserProfile?>,
    performanceSummary: AiPerformanceSummary,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectLanguage: (NyayaLanguage) -> Unit,
    onSavePreferences: (jurisdictionState: String, hearingReminders: Boolean, caseStatusAlerts: Boolean) -> Unit,
    onExportPersonalData: (onReady: (String) -> Unit) -> Unit,
    onDeletePersonalData: () -> Unit,
    onSignOut: () -> Unit,
    onReportError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = (userProfileState as? UiState.Success)?.data
    val states = listOf("Tamil Nadu", "Delhi", "Maharashtra", "Karnataka", "Kerala", "Other India")

    var jurisdiction by remember { mutableStateOf(profile?.jurisdictionState ?: "Tamil Nadu") }
    var hearingReminders by remember { mutableStateOf(profile?.hearingRemindersEnabled ?: true) }
    var caseAlerts by remember { mutableStateOf(profile?.caseStatusAlertsEnabled ?: true) }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null) {
            jurisdiction = profile.jurisdictionState
            hearingReminders = profile.hearingRemindersEnabled
            caseAlerts = profile.caseStatusAlertsEnabled
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account Summary
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = "Account avatar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        if (!email.isNullOrBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        StatusBadge(text = "Jurisdiction: $jurisdiction")
                    }
                }
            }
        }

        // Theme & Language
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Appearance & Language", style = MaterialTheme.typography.titleMedium)

                    Text("App Theme", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = themePreference == pref,
                                onClick = { onSelectTheme(pref) },
                                label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_${pref.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Preferred Language (12 Indian Languages)", style = MaterialTheme.typography.labelLarge)
                    NyayaLanguageBar(
                        selectedLanguage = selectedLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
                }
            }
        }

        // Jurisdiction & Notifications
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Jurisdiction & Case Alerts", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        states.forEach { stateName ->
                            FilterChip(
                                selected = jurisdiction == stateName,
                                onClick = { jurisdiction = stateName },
                                label = { Text(stateName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hearing Date Reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Save upcoming hearing reminders for tracked cases",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hearingReminders,
                            onCheckedChange = { hearingReminders = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Court Status Update Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Log alerts when verified court case statuses change",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = caseAlerts,
                            onCheckedChange = { caseAlerts = it }
                        )
                    }

                    Button(
                        onClick = { onSavePreferences(jurisdiction, hearingReminders, caseAlerts) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_prefs_button")
                    ) {
                        Text("Save Jurisdiction & Alert Preferences")
                    }
                }
            }
        }

        // Privacy, Data Controls & Sign Out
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
                    Text("Privacy, Data & Account", style = MaterialTheme.typography.titleMedium)

                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Privacy Policy & AI Processing Notice")
                    }

                    OutlinedButton(
                        onClick = {
                            onExportPersonalData { json ->
                                scope.launch {
                                    DocumentExporter.exportAndShareJsonAsync(
                                        context = context,
                                        fileName = "nyaya_personal_data",
                                        jsonText = json
                                    ).onFailure { err ->
                                        onReportError(err.localizedMessage ?: "Unable to export JSON.")
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_data_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export All Personal Data (JSON)")
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_data_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete My Personal Data")
                    }

                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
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
                    Text("AI Engine Performance & Reliability", style = MaterialTheme.typography.titleMedium)
                    if (performanceSummary.totalRequests == 0) {
                        Text(
                            text = "No AI requests in this session yet. Quick Answer uses gemini-3.5-flash-lite for fast direct replies; Legal Research uses gemini-4-hydrogen with statutory RAG, web grounding, and official portal links (with automatic Flash-Lite failover).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val failPct = (performanceSummary.failedRequests * 100) / performanceSummary.totalRequests.coerceAtLeast(1)
                        Text(
                            text = "Requests: ${performanceSummary.totalRequests} • Failure Rate: $failPct% • Model: ${performanceSummary.lastModelUsed}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Avg First Token: ${performanceSummary.avgFirstTokenMs} ms • Avg Total: ${performanceSummary.avgTotalLatencyMs} ms • Statutory RAG: ${performanceSummary.avgRagRetrievalMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Native Android App Details", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Version ${com.example.BuildConfig.VERSION_NAME} (Code ${com.example.BuildConfig.VERSION_CODE}) • ${com.example.BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Built natively with Kotlin, Jetpack Compose, Material 3 & Firebase. Export APK/AAB anytime from AI Studio Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LegalDisclaimerBanner()
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & AI Processing Disclosure") },
            text = {
                Text(
                    "• NYAYA AI stores your consultations, saved matters, tracked cases, reminders, bookmarks, and drafts strictly isolated under your Google-authenticated Firebase account.\n\n" +
                        "• Prompts and uploaded document excerpts are processed via Firebase AI Logic (Gemini) solely to answer your legal queries and are never sold or shared with third-party advertisers.\n\n" +
                        "• NYAYA AI provides legal information and draft templates, not formal legal representation by a licensed advocate.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Personal Data?") },
            text = {
                Text(
                    "This will permanently erase all your saved consultations, legal matters, tracked cases, drafts, reminders, and bookmarks from your NYAYA AI workspace and sign you out. This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePersonalData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
