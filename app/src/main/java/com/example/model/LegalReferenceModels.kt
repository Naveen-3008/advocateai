package com.example.model

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SourceVerificationStatus(val label: String) {
    VERIFIED_OFFICIAL_SOURCES("Verified via Official Sources & Statutes"),
    STATUTORY_RAG_GROUNDED("Grounded in Statutory Reference Library"),
    AI_ASSISTED_NEEDS_VERIFICATION("AI-Assisted — Verify on Official Portal")
}

data class GroundedSource(
    val title: String,
    val url: String,
    val domain: String = ""
)

data class AiPerformanceMetrics(
    val operation: String,
    val modelUsed: String,
    val ragRetrievalMs: Long,
    val timeToFirstTokenMs: Long,
    val totalLatencyMs: Long,
    val succeeded: Boolean
)

data class AiPerformanceSummary(
    val totalRequests: Int = 0,
    val failedRequests: Int = 0,
    val avgFirstTokenMs: Long = 0L,
    val avgTotalLatencyMs: Long = 0L,
    val avgRagRetrievalMs: Long = 0L,
    val lastModelUsed: String = ""
)

data class SectionCandidate(
    val category: String, // PRIMARY, ADDITIONAL, ALTERNATIVE, NEEDS_FACTS, UNLIKELY
    val actName: String,
    val sectionNumber: String,
    val officialHeading: String,
    val verifiedSummary: String,
    val simpleExplanation: String,
    val whyItApplies: String,
    val essentialIngredients: List<String>,
    val factsRequired: List<String>,
    val relevantEvidence: List<String>,
    val punishment: String,
    val cognizableStatus: String,
    val bailableStatus: String,
    val trialCourt: String,
    val proceduralProvision: String,
    val officialSourceUrl: String,
    val relatedJudgments: List<String>,
    val verificationLabel: String = "STATUTORY_REFERENCE" // STATUTORY_REFERENCE | UNVERIFIED_CHECK_PORTAL
)

data class SectionIdentificationResult(
    val incidentSummary: String,
    val civilVsCriminalNote: String,
    val clarifyingQuestions: List<String>,
    val complaintProcedure: String,
    val disclaimer: String,
    val verificationStatus: SourceVerificationStatus = SourceVerificationStatus.STATUTORY_RAG_GROUNDED,
    val groundedSources: List<GroundedSource> = emptyList(),
    val sections: List<SectionCandidate>
)

data class IpcBnsComparisonResult(
    val ipcSection: String,
    val ipcHeading: String,
    val ipcWordingSummary: String,
    val bnsSection: String,
    val bnsHeading: String,
    val bnsWordingSummary: String,
    val hasDirectEquivalent: Boolean,
    val keyDifferences: List<String>,
    val punishmentComparison: String,
    val commencementAndTransitionNote: String,
    val officialReferenceUrl: String,
    val verificationStatus: SourceVerificationStatus = SourceVerificationStatus.STATUTORY_RAG_GROUNDED,
    val groundedSources: List<GroundedSource> = emptyList()
)

data class JudgmentItem(
    val caseName: String,
    val court: String,
    val decisionDate: String,
    val citation: String,
    val legalQuestion: String,
    val summary: String,
    val keyParagraphs: String,
    val legalPrinciples: List<String>,
    val relevanceType: String,
    val statusNote: String,
    val officialUrl: String,
    val verificationLabel: String = "VERIFY_FULL_TEXT_ON_PORTAL"
)

data class JudgmentResearchResult(
    val querySummary: String,
    val verificationNote: String,
    val verificationStatus: SourceVerificationStatus = SourceVerificationStatus.STATUTORY_RAG_GROUNDED,
    val groundedSources: List<GroundedSource> = emptyList(),
    val judgments: List<JudgmentItem>
)

data class DocumentAnalysisResult(
    val documentType: String,
    val caseOrReferenceDetails: String,
    val policeStationOrCourt: String,
    val parties: String,
    val keyDatesAndDeadlines: List<String>,
    val recordedSections: List<String>,
    val allegationsVsFindingsNote: String,
    val simpleSummary: String,
    val importantClausesAndObligations: List<String>,
    val risksAndMissingInfo: List<String>,
    val terminologyExplained: List<String>,
    val questionsForAdvocate: List<String>,
    val officialVerificationUrls: List<String>
)

data class LegalDraftResult(
    val title: String,
    val documentType: String,
    val jurisdiction: String,
    val draftContent: String,
    val paragraphExplanations: List<String>,
    val filingOrSendingGuidance: String,
    val advocateReviewNotice: String
)

data class CaseIntelligenceReport(
    val matterTitle: String,
    val category: String,
    val natureOfDispute: String,
    val partiesInvolved: String,
    val timelineSummary: List<String>,
    val applicableFramework: String,
    val potentialArguments: List<String>,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val missingEvidence: List<String>,
    val potentialCounterarguments: List<String>,
    val possibleRemedies: List<String>,
    val proceduralConsiderations: String,
    val nextSteps: List<String>
)

data class IndianActInfo(
    val id: String,
    val title: String,
    val year: String,
    val domain: String,
    val summary: String,
    val keySections: List<String>,
    val commencementNote: String,
    val officialUrl: String
)

data class IpcBnsQuickPair(
    val ipc: String,
    val bns: String,
    val topic: String,
    val changeSummary: String,
    val sourceUrl: String
)

data class RightsScenario(
    val id: String,
    val title: String,
    val tamilTitle: String,
    val isUrgentSafety: Boolean,
    val quickSummary: String,
    val keyRights: List<String>,
    val applicableLaws: List<String>,
    val immediateSteps: List<String>,
    val helplineOrAuthority: String,
    val officialUrl: String
)

data class OfficialPortal(
    val name: String,
    val category: String,
    val description: String,
    val url: String
)
