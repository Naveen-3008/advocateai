package com.example.ai

import com.example.model.GroundedSource

enum class QueryComplexity {
    SIMPLE_FAST,
    COMPLEX_RESEARCH
}

data class RagRetrievalResult(
    val promptContextBlock: String,
    val sources: List<GroundedSource>,
    val matchedTopics: List<String>,
    val tamilNaduApplied: Boolean,
    val retrievalDurationMs: Long
)

data class EmergencyAlertInfo(
    val title: String,
    val message: String,
    val helplines: List<Pair<String, String>>
)

private data class StatutoryKnowledgeEntry(
    val id: String,
    val topic: String,
    val keywords: List<String>,
    val isTamilNaduSpecific: Boolean = false,
    val currentProvisionSummary: String,
    val transitionalOrPriorLaw: String,
    val civilVsCriminalNote: String,
    val officialUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val landmarkPrecedents: List<String> = emptyList()
)

object IndianLegalRagEngine {

    private val knowledgeEntries = listOf(
        StatutoryKnowledgeEntry(
            id = "cheating_fraud",
            topic = "Cheating, Fraud & Online Financial Scams",
            keywords = listOf(
                "cheat", "cheated", "cheating", "fraud", "scam", "upi", "cyber", "phishing",
                "otp", "bank", "money lost", "impersonat", "420", "318", "66c", "66d", "loan app"
            ),
            currentProvisionSummary = "BNS 2023 Sec. 318 (Cheating; Sec. 318(4) cheating & dishonestly inducing delivery of property, up to 7 years + fine); BNS Sec. 316(2) (Criminal breach of trust, up to 5 years / fine); IT Act 2000 Sec. 66C (Identity theft) & Sec. 66D (Cheating by personation via computer resource); BSA 2023 Sec. 61 & 63 (Admissibility & certificate for screenshots/chats/bank logs).",
            transitionalOrPriorLaw = "For offences committed before 1 July 2024: IPC Sec. 415/420 (Cheating) and IPC Sec. 406 (Criminal breach of trust), IEA Sec. 65B for electronic records (BNSS Sec. 531 transition).",
            civilVsCriminalNote = "Criminal cheating requires dishonest/fraudulent intention from the inception of the transaction; ordinary non-payment of debt or commercial default without initial deceit is primarily civil.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — BNS 2023 & IT Act 2000",
            sourceDomain = "indiacode.nic.in",
            landmarkPrecedents = listOf(
                "Hridaya Ranjan Prasad Verma v. State of Bihar (2000) 4 SCC 168 — Distinction between mere breach of contract and criminal cheating from inception."
            )
        ),
        StatutoryKnowledgeEntry(
            id = "fir_police_arrest",
            topic = "FIR Registration, Police Complaint & Arrest Safeguards",
            keywords = listOf(
                "fir", "police", "complaint", "station", "arrest", "detain", "custody",
                "bail", "anticipatory", "refuse", "zero fir", "csr", "charge sheet", "chargesheet", "summons", "173", "154", "41a"
            ),
            currentProvisionSummary = "BNSS 2023 Sec. 173 (Mandatory FIR for cognizable offences; Zero FIR at any police station; e-FIR; Sec. 173(4) SP escalation if refused); BNSS Sec. 175(3) (Magistrate direction to register FIR/investigate); BNSS Sec. 35 (Arrest criteria & notice of appearance); Constitution Art. 21 & 22 (Right to know grounds of arrest, consult advocate, and Magistrate production within 24 hours).",
            transitionalOrPriorLaw = "Pre-1 July 2024 offences/FIRs: CrPC 1973 Sec. 154 (FIR), Sec. 156(3) (Magistrate order), Sec. 41 & 41A (Arrest safeguards), Sec. 437-439 (Bail).",
            civilVsCriminalNote = "An FIR or Charge Sheet records allegations and investigation findings; guilt is decided only by the trial court after framing charges and evaluating evidence.",
            officialUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html",
            sourceTitle = "NCRB Sankalan — BNSS 2023 Criminal Procedure",
            sourceDomain = "ncrb.mha.gov.in",
            landmarkPrecedents = listOf(
                "Lalita Kumari v. Govt. of Uttar Pradesh (2014) 2 SCC 1 — Mandatory FIR registration in cognizable offences.",
                "Arnesh Kumar v. State of Bihar (2014) 8 SCC 273 — Safeguards against mechanical arrest for offences punishable up to 7 years.",
                "Satender Kumar Antil v. CBI (2022) 10 SCC 51 — Guidelines on bail and compliance with notice of appearance.",
                "D.K. Basu v. State of West Bengal (1997) 1 SCC 416 — Custodial arrest & detention safeguards."
            )
        ),
        StatutoryKnowledgeEntry(
            id = "employment_salary",
            topic = "Unpaid Salary, Wrongful Termination & Workplace Dues",
            keywords = listOf(
                "salary", "wage", "wages", "employer", "company", "hr", "resign", "terminated",
                "termination", "firing", "pf", "provident fund", "gratuity", "relieving", "full and final", "notice period"
            ),
            currentProvisionSummary = "Payment of Wages Act 1936 Sec. 5 & 15 (timely wages & claims for unlawful deductions); Industrial Disputes Act 1947 Sec. 2A & 33C(2) (dismissal & recovery of monetary dues for workmen); EPF & MP Act 1952 (PF non-deposit); Indian Contract Act 1872 (civil suit for notice pay/contractual arrears for non-workmen/managerial staff).",
            transitionalOrPriorLaw = "Central Industrial Relations / Wages Codes enacted in 2019–2020 await full notified enforcement across all states; check current Labour Department notifications.",
            civilVsCriminalNote = "Withheld salary or Full-and-Final delay is primarily an employment/civil/labour dispute — NOT criminal cheating — unless fabricated company/job scam or PF deduction-without-deposit criminal breach exists.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — Labour & Wage Statutes",
            sourceDomain = "indiacode.nic.in"
        ),
        StatutoryKnowledgeEntry(
            id = "tn_tenancy_landlord",
            topic = "Tamil Nadu Tenancy, Rent & Security Deposit Disputes",
            keywords = listOf(
                "rent", "landlord", "tenant", "deposit", "advance", "evict", "eviction", "lease", "vacate", "house owner"
            ),
            isTamilNaduSpecific = true,
            currentProvisionSummary = "Tamil Nadu Regulation of Rights and Responsibilities of Landlords and Tenants Act, 2017 (TNRRRLT Act): Sec. 4 (Mandatory written tenancy agreement & Rent Authority registration), Sec. 11 (Security deposit cap & refund on handing over vacant possession after legitimate deductions), Sec. 21 (Grounds for eviction before Rent Court); Transfer of Property Act 1882 & Specific Relief Act 1963 (against forcible dispossession).",
            transitionalOrPriorLaw = "Replaced the Tamil Nadu Buildings (Lease and Rent Control) Act, 1960.",
            civilVsCriminalNote = "Security deposit withholding is normally a civil/Rent Authority dispute unless criminal intimidation, trespass, or physical lock-out occurs.",
            officialUrl = "https://www.tn.gov.in/",
            sourceTitle = "Tamil Nadu Government — TNRRRLT Tenancy Act, 2017",
            sourceDomain = "tn.gov.in"
        ),
        StatutoryKnowledgeEntry(
            id = "general_tenancy_property",
            topic = "Tenancy, Property, Boundary & Real Estate (RERA)",
            keywords = listOf(
                "rent", "landlord", "tenant", "deposit", "property", "land", "patta", "chitta",
                "encroachment", "trespass", "boundary", "builder", "flat", "rera", "sale deed", "partition", "inheritance", "will"
            ),
            currentProvisionSummary = "Transfer of Property Act 1882; Specific Relief Act 1963 Sec. 6 & 36–38 (recovery of possession & injunction against forcible dispossession); Real Estate (Regulation and Development) Act (RERA) 2016 Sec. 18 & 31 (refund/compensation for builder delay); BNS 2023 Sec. 329 (Criminal trespass if unlawful forcible entry/intimidation occurs).",
            transitionalOrPriorLaw = "Pre-1 July 2024 criminal trespass fell under IPC Sec. 441/447. State Rent Control Acts vary by state.",
            civilVsCriminalNote = "Ownership, boundary, partition, and builder delay are primarily civil/RERA matters unless forged deeds (BNS Sec. 336/338) or violent dispossession occurred.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — Property, Specific Relief & RERA",
            sourceDomain = "indiacode.nic.in"
        ),
        StatutoryKnowledgeEntry(
            id = "tn_state_special_laws",
            topic = "Tamil Nadu Special Protection Statutes & State Portals",
            keywords = listOf(
                "tamil nadu", "chennai", "coimbatore", "madurai", "trichy", "salem", "kanchipuram",
                "kandhuvatti", "usury", "exorbitant interest", "harassment of woman", "shops",
                "ec", "tnreginet", "patta", "tnslsa", "tnpolice", "tn"
            ),
            isTamilNaduSpecific = true,
            currentProvisionSummary = "Tamil Nadu Prohibition of Charging Exorbitant Interest Act, 2003 (Kandhuvatti / predatory lending); Tamil Nadu Prohibition of Harassment of Woman Act, 1998 (Sec. 4 penalty for harassment at public/educational/workplace/transport); Tamil Nadu Shops and Establishments Act, 1947 (hours, leave, wrongful termination appeal Sec. 41); TNSLSA (tnslsa.tn.gov.in) for free legal aid & Lok Adalat; TN Police Citizen Portal (eservices.tnpolice.gov.in).",
            transitionalOrPriorLaw = "Operates alongside central BNS/BNSS/BSA 2023 and central labour/civil statutes in Tamil Nadu.",
            civilVsCriminalNote = "Exorbitant interest harassment and harassment of women carry criminal penalties under TN state statutes in addition to BNS.",
            officialUrl = "https://www.tn.gov.in/",
            sourceTitle = "Government of Tamil Nadu & TNSLSA Official Portals",
            sourceDomain = "tn.gov.in"
        ),
        StatutoryKnowledgeEntry(
            id = "threats_hurt_harassment",
            topic = "Threats, Intimidation, Assault & Cyberstalking",
            keywords = listOf(
                "threat", "threaten", "threatening", "blackmail", "extort", "extortion", "hurt",
                "assault", "beat", "hit", "stalk", "stalking", "harass", "harassment", "abuse",
                "defamation", "morph", "nude", "intimate", "506", "351", "354", "323"
            ),
            currentProvisionSummary = "BNS 2023 Sec. 351 (Criminal intimidation; Sec. 351(3) threat of death/grievous hurt/destruction); BNS Sec. 308 (Extortion); BNS Sec. 115 (Voluntarily causing hurt) & Sec. 117 (Grievous hurt); BNS Sec. 74–79 (Assault/outraging modesty, sexual harassment, stalking Sec. 78); BNS Sec. 356 (Defamation); IT Act 2000 Sec. 66E & 67 (Privacy violation & obscene electronic material).",
            transitionalOrPriorLaw = "Pre-1 July 2024: IPC Sec. 506, 384, 323, 325, 354, 354D, 499/500.",
            civilVsCriminalNote = "Credible threats of physical harm, extortion, or non-consensual intimate image abuse are criminal offences; urgent safety comes first (Dial 112 / 181 / 1930).",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — BNS 2023 Offences Against Body & IT Act",
            sourceDomain = "indiacode.nic.in",
            landmarkPrecedents = listOf(
                "Shreya Singhal v. Union of India (2015) 5 SCC 1 — Struck down Sec. 66A IT Act; clarified Sec. 79 intermediary takedown."
            )
        ),
        StatutoryKnowledgeEntry(
            id = "domestic_family",
            topic = "Domestic Violence, Matrimonial Cruelty & Maintenance",
            keywords = listOf(
                "domestic", "husband", "wife", "in-laws", "dowry", "maintenance", "alimony",
                "divorce", "custody", "498a", "cruelty", "beat", "spouse", "child support", "125", "144"
            ),
            currentProvisionSummary = "Protection of Women from Domestic Violence Act, 2005 Sec. 12, 17–22 (Protection, residence, monetary & custody orders — civil relief); BNS 2023 Sec. 85 & 86 (Cruelty by husband/relatives); BNSS 2023 Sec. 144 (Maintenance of wives, children, and parents); Dowry Prohibition Act 1961.",
            transitionalOrPriorLaw = "Pre-1 July 2024: IPC Sec. 498A (now split into BNS 85 & 86); CrPC Sec. 125 (now BNSS Sec. 144).",
            civilVsCriminalNote = "DV Act Sec. 12 and BNSS Sec. 144 maintenance are protective/civil remedies before a Magistrate; BNS Sec. 85 is a cognizable criminal offence subject to Arnesh Kumar arrest safeguards.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — DV Act 2005, BNS & BNSS",
            sourceDomain = "indiacode.nic.in"
        ),
        StatutoryKnowledgeEntry(
            id = "consumer_ecommerce",
            topic = "Consumer Complaints, Defective Goods & Service Deficiency",
            keywords = listOf(
                "consumer", "refund", "defective", "warranty", "service", "ecommerce", "e-commerce",
                "flipkart", "amazon", "airline", "insurance", "hospital", "medical negligence", "1915", "edaakhil"
            ),
            currentProvisionSummary = "Consumer Protection Act, 2019 Sec. 2(9), 34–35 (District Consumer Commission up to Rs. 50 lakh), Sec. 69 (2-year limitation period), Consumer Protection (E-Commerce) Rules, 2020; National Consumer Helpline (1915) and e-Daakhil online filing.",
            transitionalOrPriorLaw = "Replaced the Consumer Protection Act, 1986.",
            civilVsCriminalNote = "Product defect, billing excess, and service deficiency are civil consumer remedies (refund/compensation), not criminal cheating unless deliberate scamming exists.",
            officialUrl = "https://consumerhelpline.gov.in/",
            sourceTitle = "National Consumer Helpline & Consumer Protection Act, 2019",
            sourceDomain = "consumerhelpline.gov.in"
        ),
        StatutoryKnowledgeEntry(
            id = "cheque_loan_debt",
            topic = "Cheque Bounce (NI Act Sec. 138), Legal Notices & Recovery Harassment",
            keywords = listOf(
                "cheque", "bounce", "dishonour", "138", "legal notice", "notice", "loan", "emi",
                "recovery agent", "rbi", "debt", "promissory", "recovery"
            ),
            currentProvisionSummary = "Negotiable Instruments Act, 1881 Sec. 138 & 142 (Strict statutory timelines: cheque presentation within validity, demand notice within 30 days of bank return memo, 15-day drawer payment window, complaint within 1 month thereafter); RBI Fair Practices Code / Recovery Agent Directions (no calls/visits outside 8 AM–7 PM, no threats/third-party shaming; escalate to RBI CMS).",
            transitionalOrPriorLaw = "NI Act Sec. 138 remains unchanged in force alongside BNS/BNSS.",
            civilVsCriminalNote = "Failure to repay a loan is civil, NOT a crime; recovery agents using intimidation or privacy abuse violate RBI rules and BNS Sec. 351 / IT Act.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — Negotiable Instruments Act, 1881 & RBI CMS",
            sourceDomain = "indiacode.nic.in"
        ),
        StatutoryKnowledgeEntry(
            id = "rti_constitution_courts",
            topic = "RTI Act 2005, Constitutional Rights & eCourts Procedures",
            keywords = listOf(
                "rti", "information", "public authority", "writ", "fundamental right", "constitution",
                "article", "high court", "supreme court", "ecourts", "cnr", "hearing", "case status", "legal aid", "nalsa"
            ),
            currentProvisionSummary = "Right to Information Act, 2005 Sec. 6 & 7 (30-day response; 48 hours for life/liberty; Sec. 19 First & Second Appeal); Constitution of India Art. 14, 19, 21, 22, 32 (Supreme Court) & 226 (High Court writs); NALSA / Legal Services Authorities Act, 1987 (free legal aid under Sec. 12 for eligible categories; Helpline 15100).",
            transitionalOrPriorLaw = "In continuous force nationwide.",
            civilVsCriminalNote = "Case status, daily orders, and cause lists must always be verified directly via CNR / Case Number on official eCourts, High Court, or Supreme Court portals.",
            officialUrl = "https://services.ecourts.gov.in/",
            sourceTitle = "eCourts Services & Legislative Department",
            sourceDomain = "ecourts.gov.in"
        ),
        StatutoryKnowledgeEntry(
            id = "motor_accident",
            topic = "Road Accidents, MACT Compensation & Good Samaritan Rights",
            keywords = listOf(
                "accident", "vehicle", "car", "bike", "rash", "negligent", "mact", "insurance",
                "hit and run", "compensation", "good samaritan", "279", "304a", "281", "106"
            ),
            currentProvisionSummary = "Motor Vehicles Act, 1988 (2019 Amendment) Sec. 134A (Good Samaritan legal protection), Sec. 161 (Hit-and-run solatium), Sec. 166 (MACT compensation claim); BNS 2023 Sec. 281 (Rash driving) & Sec. 106 (Causing death by negligence; note BNS Sec. 106(2) commencement status should be verified against official notification).",
            transitionalOrPriorLaw = "Pre-1 July 2024: IPC Sec. 279 (rash driving), Sec. 304A (death by negligence).",
            civilVsCriminalNote = "MACT compensation claims proceed independently of criminal rash-driving prosecution.",
            officialUrl = "https://www.indiacode.nic.in/",
            sourceTitle = "India Code — Motor Vehicles Act 1988 & BNS 2023",
            sourceDomain = "indiacode.nic.in"
        )
    )

    fun retrieveRelevantLaw(
        query: String,
        jurisdiction: String,
        maxEntries: Int = 3
    ): RagRetrievalResult {
        val startNs = System.nanoTime()
        val normalizedQuery = query.lowercase()
        val normalizedJurisdiction = jurisdiction.lowercase()
        val isTnContext = "tamil nadu" in normalizedJurisdiction ||
            "puducherry" in normalizedJurisdiction ||
            "tamil nadu" in normalizedQuery ||
            "chennai" in normalizedQuery ||
            "tn " in normalizedQuery ||
            "tnrrlt" in normalizedQuery ||
            "tnslsa" in normalizedQuery

        val scored = knowledgeEntries.mapNotNull { entry ->
            if (entry.isTamilNaduSpecific && !isTnContext) {
                return@mapNotNull null
            }
            val keywordHits = entry.keywords.count { kw -> kw in normalizedQuery }
            val stateBoost = if (entry.isTamilNaduSpecific && isTnContext && keywordHits > 0) 2 else 0
            val score = keywordHits + stateBoost
            if (score > 0) entry to score else null
        }.sortedByDescending { it.second }
            .take(maxEntries)
            .map { it.first }

        val finalEntries = if (scored.isNotEmpty()) {
            scored
        } else {
            buildList {
                add(knowledgeEntries.first { it.id == "rti_constitution_courts" })
                if (isTnContext) {
                    add(knowledgeEntries.first { it.id == "tn_state_special_laws" })
                }
            }
        }

        val contextBlock = buildString {
            appendLine("VERIFIED STATUTORY REFERENCE CONTEXT (Jurisdiction: $jurisdiction; Current law: BNS/BNSS/BSA 2023 in force from 1 July 2024):")
            for (entry in finalEntries) {
                appendLine("- [${entry.topic}]")
                appendLine("  Current law: ${entry.currentProvisionSummary}")
                appendLine("  Prior/Transitional: ${entry.transitionalOrPriorLaw}")
                appendLine("  Civil vs Criminal: ${entry.civilVsCriminalNote}")
                if (entry.landmarkPrecedents.isNotEmpty()) {
                    appendLine("  Verified SC Precedents: ${entry.landmarkPrecedents.joinToString("; ")}")
                }
                appendLine("  Official source: ${entry.officialUrl}")
            }
        }.trim()

        val baseSources = finalEntries.map {
            GroundedSource(
                title = it.sourceTitle,
                url = it.officialUrl,
                domain = it.sourceDomain
            )
        }.distinctBy { it.url }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return RagRetrievalResult(
            promptContextBlock = contextBlock,
            sources = baseSources,
            matchedTopics = finalEntries.map { it.topic },
            tamilNaduApplied = finalEntries.any { it.isTamilNaduSpecific } || isTnContext,
            retrievalDurationMs = elapsedMs
        )
    }

    fun classifyQueryComplexity(
        query: String,
        hasAttachment: Boolean
    ): QueryComplexity {
        if (hasAttachment) return QueryComplexity.COMPLEX_RESEARCH
        val trimmed = query.trim().lowercase()
        val wordCount = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }.size

        val simpleExactOrStarts = listOf(
            "hi", "hello", "hey", "vanakkam", "namaste", "thanks", "thank you", "ok", "okay",
            "yes", "no", "explain simply", "explain more", "what next", "what should i do next",
            "summarize", "short answer", "meaning of", "what is ", "define ", "helpline"
        )
        val complexKeywords = listOf(
            "fir", "charge sheet", "chargesheet", "notice", "section", "bns", "bnss", "ipc", "crpc",
            "bsa", "draft", "case", "court", "judgment", "supreme court", "high court", "cheated",
            "fraud", "scam", "salary", "landlord", "deposit", "property", "divorce", "domestic",
            "arrest", "bail", "contract", "threat", "accident", "consumer", "rera", "cheque"
        )

        val hasComplexSignals = complexKeywords.any { it in trimmed }
        if (!hasComplexSignals && wordCount <= 14) {
            return QueryComplexity.SIMPLE_FAST
        }
        if (wordCount <= 8 && simpleExactOrStarts.any { trimmed.startsWith(it) } && !("fir" in trimmed || "section" in trimmed)) {
            return QueryComplexity.SIMPLE_FAST
        }
        return QueryComplexity.COMPLEX_RESEARCH
    }

    fun detectEmergencyContext(query: String): EmergencyAlertInfo? {
        val lower = query.lowercase()
        return when {
            listOf("arrest", "custody", "detained", "police picked", "lockup").any { it in lower } ->
                EmergencyAlertInfo(
                    title = "Arrest / Detention Safeguards",
                    message = "Know the grounds of arrest, contact family/advocate immediately, and demand Magistrate production within 24 hours.",
                    helplines = listOf("112" to "Emergency Police", "15100" to "Free Legal Aid (NALSA)")
                )
            listOf("domestic violence", "husband beat", "physical threat", "kill me", "assault", "in danger", "stalking").any { it in lower } ->
                EmergencyAlertInfo(
                    title = "Immediate Personal Safety Priority",
                    message = "If you are in immediate danger, move to a safe place and reach emergency services right now.",
                    helplines = listOf("112" to "Emergency", "181" to "Women Helpline", "15100" to "Free Legal Aid")
                )
            listOf("upi", "scam", "fraud", "money deducted", "otp", "phishing", "loan app", "hacked", "cyber").any { it in lower } ->
                EmergencyAlertInfo(
                    title = "Cyber Fraud Golden Hour Action",
                    message = "Report immediately on 1930 with your UTR / Transaction ID to attempt freezing recipient bank funds.",
                    helplines = listOf("1930" to "Cyber Crime Helpline", "112" to "Emergency")
                )
            else -> null
        }
    }
}
