package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ResponseMode(
    val code: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    QUICK_ANSWER(
        code = "QUICK_ANSWER",
        label = "Quick Answer",
        shortLabel = "Quick",
        subtitle = "Faster model • Direct explanation"
    ),
    LEGAL_RESEARCH(
        code = "LEGAL_RESEARCH",
        label = "Legal Research",
        shortLabel = "Research",
        subtitle = "Statutes, amendments, judgments & sources"
    );

    companion object {
        fun fromCode(raw: String?): ResponseMode =
            entries.firstOrNull { it.code == raw || it.name == raw } ?: QUICK_ANSWER
    }
}

enum class NyayaLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
    val bcp47: String,
    val isRtl: Boolean = false
) {
    EN("EN", "English", "English", "en-IN"),
    TA("TA", "Tamil", "தமிழ்", "ta-IN"),
    HI("HI", "Hindi", "हिन्दी", "hi-IN"),
    TE("TE", "Telugu", "తెలుగు", "te-IN"),
    KN("KN", "Kannada", "ಕನ್ನಡ", "kn-IN"),
    ML("ML", "Malayalam", "മലയാളം", "ml-IN"),
    BN("BN", "Bengali", "বাংলা", "bn-IN"),
    MR("MR", "Marathi", "मराठी", "mr-IN"),
    GU("GU", "Gujarati", "ગુજરાતી", "gu-IN"),
    PA("PA", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN"),
    OR("OR", "Odia", "ଓଡ଼ିଆ", "or-IN"),
    UR("UR", "Urdu", "اردو", "ur-IN", isRtl = true),
    TA_EN("TA_EN", "Tanglish", "தமிழ் + Eng", "ta-IN");

    companion object {
        fun fromCode(raw: String?): NyayaLanguage =
            entries.firstOrNull { it.code == raw } ?: EN
    }
}

enum class MatterStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved"),
    CLOSED("Closed (Archived)");

    companion object {
        fun fromCode(raw: String?): MatterStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class CourtLevel(val label: String, val portalUrl: String) {
    DISTRICT("District / Trial Court", "https://services.ecourts.gov.in/"),
    HIGH_COURT("High Court", "https://hcservices.ecourts.gov.in/"),
    SUPREME_COURT("Supreme Court of India", "https://www.sci.gov.in/"),
    TRIBUNAL("Consumer / RERA / Tribunal", "https://njdg.ecourts.gov.in/");

    companion object {
        fun fromCode(raw: String?): CourtLevel =
            entries.firstOrNull { it.name == raw } ?: DISTRICT
    }
}

enum class DocumentKind {
    ANALYSIS,
    DRAFT;

    companion object {
        fun fromCode(raw: String?): DocumentKind =
            entries.firstOrNull { it.name == raw } ?: ANALYSIS
    }
}

enum class ReminderSource(val label: String) {
    USER_REMINDER("Personal Reminder"),
    CASE_UPDATE("Court Case Update");

    companion object {
        fun fromCode(raw: String?): ReminderSource =
            entries.firstOrNull { it.name == raw } ?: USER_REMINDER
    }
}

enum class BookmarkType(val label: String) {
    JUDGMENT("Judgment"),
    SECTION("Statutory Section");

    companion object {
        fun fromCode(raw: String?): BookmarkType =
            entries.firstOrNull { it.name == raw } ?: SECTION
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val preferredLanguage: String = NyayaLanguage.EN.code,
    val jurisdictionState: String = "Tamil Nadu",
    val hearingRemindersEnabled: Boolean = true,
    val caseStatusAlertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topic: String = "General Legal Query",
    val languageCode: String = NyayaLanguage.EN.code,
    val summary: String? = null,
    val messageCount: Long = 0L,
    val lastMessagePreview: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val languageCode: String = NyayaLanguage.EN.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalMatter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "General",
    val jurisdiction: String = "Tamil Nadu",
    val status: String = MatterStatus.OPEN.name,
    val description: String = "",
    val parties: String? = null,
    val applicableLaws: String? = null,
    val strengths: String? = null,
    val weaknesses: String? = null,
    val nextSteps: String? = null,
    val personalNotes: String? = null,
    val timelineEntries: List<String> = emptyList(),
    val evidenceChecklist: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrackedCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cnrNumber: String? = null,
    val caseNumber: String = "",
    val caseTitle: String = "",
    val courtName: String = "",
    val courtLevel: String = CourtLevel.DISTRICT.name,
    val caseType: String? = null,
    val petitioner: String? = null,
    val respondent: String? = null,
    val advocateName: String? = null,
    val filingDate: String? = null,
    val nextHearingDate: String? = null,
    val currentStatus: String = "Pending",
    val currentStage: String? = null,
    val officialSourceUrl: String = "https://services.ecourts.gov.in/",
    val verificationNote: String? = null,
    val lastVerifiedAtText: String? = null,
    val availableOrdersSummary: String? = null,
    val timelineLogs: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalDocumentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val kind: String = DocumentKind.ANALYSIS.name,
    val documentType: String = "Legal Document",
    val sourceFileName: String? = null,
    val extractedOrDraftText: String = "",
    val summary: String? = null,
    val identifiedSections: String? = null,
    val risksAndDeadlines: String? = null,
    val questionsForAdvocate: String? = null,
    val draftVerifiedDisclaimer: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String? = null,
    val dueDateText: String = "",
    val sourceType: String = ReminderSource.USER_REMINDER.name,
    val linkedCaseId: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookmarkType: String = BookmarkType.SECTION.name,
    val title: String = "",
    val subtitle: String? = null,
    val citationOrAct: String = "",
    val summary: String = "",
    val officialUrl: String = "https://www.indiacode.nic.in/",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun mapOfNonNull(vararg pairs: Pair<String, Any?>): Map<String, Any> {
    val result = linkedMapOf<String, Any>()
    for ((k, v) in pairs) {
        if (v != null) result[k] = v
    }
    return result
}

fun serverTimestampsCreate(): List<Pair<String, Any>> = listOf(
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)
