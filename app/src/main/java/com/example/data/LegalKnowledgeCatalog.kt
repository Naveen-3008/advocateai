package com.example.data

import com.example.model.IndianActInfo
import com.example.model.IpcBnsQuickPair
import com.example.model.OfficialPortal
import com.example.model.RightsScenario

object LegalKnowledgeCatalog {

    val suggestedPrompts = listOf(
        "Someone cheated me. What can I do?",
        "My employer hasn't paid my salary.",
        "I received a legal notice.",
        "My landlord is not returning my deposit.",
        "Someone is threatening me.",
        "I am facing a property dispute.",
        "I want to file a police complaint.",
        "Someone committed online fraud.",
        "I want to understand my legal rights.",
        "I want to check my court case."
    )

    val officialPortals = listOf(
        OfficialPortal(
            name = "India Code (Central & State Acts)",
            category = "Legislation",
            description = "Official Government of India repository of updated Central and State statutes.",
            url = "https://www.indiacode.nic.in/"
        ),
        OfficialPortal(
            name = "NCRB Sankalan (IPC-BNS Portal)",
            category = "Criminal Law",
            description = "Official National Crime Records Bureau guide to BNS, BNSS, and BSA, 2023.",
            url = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        OfficialPortal(
            name = "eCourts Services (District Courts)",
            category = "Case Tracking",
            description = "Official CNR, Case Number, FIR, and Party search across Indian District & Taluka Courts.",
            url = "https://services.ecourts.gov.in/"
        ),
        OfficialPortal(
            name = "High Court eServices",
            category = "Case Tracking",
            description = "Official portal for Madras High Court & all Indian High Courts case status and orders.",
            url = "https://hcservices.ecourts.gov.in/"
        ),
        OfficialPortal(
            name = "Supreme Court of India",
            category = "Judgments & Cases",
            description = "Official Supreme Court case status, cause lists, daily orders, and judgments.",
            url = "https://www.sci.gov.in/"
        ),
        OfficialPortal(
            name = "eCourts Judgment Search",
            category = "Judgments",
            description = "Official free search portal for High Court and District Court judgments.",
            url = "https://judgments.ecourts.gov.in/"
        ),
        OfficialPortal(
            name = "National Judicial Data Grid (NJDG)",
            category = "Judiciary Data",
            description = "Official statistical & pendency dashboard for Indian courts.",
            url = "https://njdg.ecourts.gov.in/"
        ),
        OfficialPortal(
            name = "NALSA (Free Legal Aid)",
            category = "Legal Aid",
            description = "National Legal Services Authority — free advocate support for eligible citizens.",
            url = "https://nalsa.gov.in/"
        ),
        OfficialPortal(
            name = "Tamil Nadu State Legal Services Authority",
            category = "Tamil Nadu",
            description = "TNSLSA & District Legal Services Authorities (DLSA) for Tamil Nadu legal aid and Lok Adalat.",
            url = "https://www.tnslsa.tn.gov.in/"
        ),
        OfficialPortal(
            name = "Tamil Nadu Police Citizen Portal",
            category = "Tamil Nadu",
            description = "Official TN Police online complaint, FIR view, and CSR status portal.",
            url = "https://eservices.tnpolice.gov.in/"
        ),
        OfficialPortal(
            name = "Tamil Nadu Government Portal",
            category = "Tamil Nadu",
            description = "Official Tamil Nadu Acts, notifications, e-Sevai, and department resources.",
            url = "https://www.tn.gov.in/"
        ),
        OfficialPortal(
            name = "National Cyber Crime Reporting Portal",
            category = "Cybercrime",
            description = "Report online financial fraud or cyber harassment (Helpline 1930).",
            url = "https://cybercrime.gov.in/"
        )
    )

    val coreActs = listOf(
        IndianActInfo(
            id = "constitution",
            title = "Constitution of India",
            year = "1950",
            domain = "Constitutional Law",
            summary = "Fundamental Rights (Part III: Articles 14-32), Directive Principles (Part IV), and Writ Remedies before Supreme Court (Art. 32) and High Courts (Art. 226).",
            keySections = listOf(
                "Art. 14: Equality before law",
                "Art. 19: Freedom of speech, assembly & profession",
                "Art. 21: Protection of life & personal liberty",
                "Art. 22: Protection against arrest & detention",
                "Art. 32 & 226: Constitutional writ remedies"
            ),
            commencementNote = "In force from 26 January 1950 (with subsequent constitutional amendments).",
            officialUrl = "https://legislative.gov.in/constitution-of-india/"
        ),
        IndianActInfo(
            id = "bns_2023",
            title = "Bharatiya Nyaya Sanhita (BNS), 2023",
            year = "2023",
            domain = "Criminal Law (Substantive)",
            summary = "Replaces the Indian Penal Code (IPC), 1860 as India's primary substantive criminal code for offences committed on or after 1 July 2024.",
            keySections = listOf(
                "Sec. 103: Punishment for murder",
                "Sec. 115: Voluntarily causing hurt",
                "Sec. 303: Theft",
                "Sec. 316: Criminal breach of trust",
                "Sec. 318: Cheating",
                "Sec. 351: Criminal intimidation",
                "Sec. 356: Defamation"
            ),
            commencementNote = "Commenced on 1 July 2024; offences prior to 1 July 2024 remain governed by IPC 1860.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "bnss_2023",
            title = "Bharatiya Nagarik Suraksha Sanhita (BNSS), 2023",
            year = "2023",
            domain = "Criminal Procedure",
            summary = "Replaces CrPC, 1973 for FIR registration (including Zero FIR & e-FIR), arrest safeguards, police investigation, bail, and trial procedure.",
            keySections = listOf(
                "Sec. 35: When police may arrest without warrant",
                "Sec. 173: Information in cognizable cases (Zero FIR / e-FIR)",
                "Sec. 175(3): Magistrate direction for investigation",
                "Sec. 193: Police report (Charge Sheet) timeline",
                "Sec. 480-483: Bail & anticipatory bail provisions"
            ),
            commencementNote = "Commenced on 1 July 2024; pending pre-July 2024 trials/appeals have transitional rules under Sec. 531 BNSS.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "bsa_2023",
            title = "Bharatiya Sakshya Adhiniyam (BSA), 2023",
            year = "2023",
            domain = "Evidence Law",
            summary = "Replaces the Indian Evidence Act, 1872 and updates rules for electronic/digital records, chats, CCTV, emails, and admissibility certificates.",
            keySections = listOf(
                "Sec. 57: Primary evidence (includes electronic records)",
                "Sec. 61: Admissibility of electronic or digital records",
                "Sec. 63: Certificate for electronic record admissibility (replaces 65B IEA)"
            ),
            commencementNote = "Commenced on 1 July 2024.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "it_act",
            title = "Information Technology Act, 2000",
            year = "2000",
            domain = "Cyber & Digital Law",
            summary = "Governs electronic records, cyber fraud, identity theft, impersonation, and unauthorized computer access.",
            keySections = listOf(
                "Sec. 43 & 66: Computer-related offences",
                "Sec. 66C: Identity theft",
                "Sec. 66D: Cheating by personation using computer resource",
                "Sec. 66E: Violation of privacy",
                "Sec. 67: Publishing obscene material electronically"
            ),
            commencementNote = "Note: Sec. 66A was struck down by the Supreme Court in Shreya Singhal v. Union of India (2015).",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "consumer_2019",
            title = "Consumer Protection Act, 2019",
            year = "2019",
            domain = "Consumer Rights",
            summary = "Protects consumers against defective goods, deficient services, e-commerce unfair trade practices, and misleading advertisements via Consumer Commissions (e-Daakhil).",
            keySections = listOf(
                "Sec. 2(9): Consumer rights",
                "Sec. 34-35: District Commission jurisdiction & e-filing",
                "Sec. 69: 2-year limitation period from cause of action"
            ),
            commencementNote = "Commenced in July 2020; replaces Consumer Protection Act, 1986.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "rti_2005",
            title = "Right to Information Act, 2005",
            year = "2005",
            domain = "Public Accountability",
            summary = "Empowers Indian citizens to seek records and information from public authorities within 30 days (48 hours for life or liberty).",
            keySections = listOf(
                "Sec. 6: Request for obtaining information",
                "Sec. 7: Disposal within 30 days",
                "Sec. 8: Exemptions from disclosure",
                "Sec. 19: First & Second Appeal"
            ),
            commencementNote = "Applies across India; Tamil Nadu has state RTI rules and State Information Commission.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "tn_tenancy",
            title = "TN Regulation of Rights & Responsibilities of Landlords and Tenants Act, 2017",
            year = "2017",
            domain = "Tamil Nadu State Law",
            summary = "Governs residential and commercial tenancies in Tamil Nadu, mandatory written tenancy registration, security deposit caps/refunds, and Rent Authority/Rent Court remedies.",
            keySections = listOf(
                "Sec. 4: Mandatory written tenancy agreement & registration",
                "Sec. 11: Security deposit limits & refund on vacation",
                "Sec. 21: Grounds for eviction before Rent Court"
            ),
            commencementNote = "State-specific legislation for Tamil Nadu (replaced TN Buildings Lease & Rent Control Act, 1960).",
            officialUrl = "https://www.tn.gov.in/"
        ),
        IndianActInfo(
            id = "ni_act_1881",
            title = "Negotiable Instruments Act, 1881 (Sec. 138)",
            year = "1881",
            domain = "Banking & Cheque Dishonour",
            summary = "Addresses cheque bounce / dishonour for insufficient funds with strict statutory notice timelines (30 days demand notice, 15 days payment window, 1 month complaint).",
            keySections = listOf(
                "Sec. 138: Dishonour of cheque for insufficiency of funds",
                "Sec. 142: Cognizance & strict limitation timelines",
                "Sec. 143A: Interim compensation"
            ),
            commencementNote = "Strict statutory timelines apply; verify dates carefully with an advocate.",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "dv_act_2005",
            title = "Protection of Women from Domestic Violence Act, 2005",
            year = "2005",
            domain = "Family & Protection",
            summary = "Provides civil protection orders, residence orders, monetary relief, and custody orders against physical, emotional, verbal, sexual, or economic abuse.",
            keySections = listOf(
                "Sec. 12: Application to Magistrate",
                "Sec. 18: Protection orders",
                "Sec. 19: Residence orders",
                "Sec. 20: Monetary relief"
            ),
            commencementNote = "Emergency helpline: 181 (Women) / 112 (Police).",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        IndianActInfo(
            id = "labour_wages",
            title = "Payment of Wages Act, 1936 & TN Shops & Establishments Act, 1947",
            year = "1936 / 1947",
            domain = "Employment & Labour",
            summary = "Protects employees against delayed or withheld wages, unauthorized deductions, and unlawful termination; Labour Commissioner / Authority claims.",
            keySections = listOf(
                "Sec. 5 Payment of Wages: Time of payment",
                "Sec. 15: Claims for delayed/deducted wages",
                "Industrial Disputes Act Sec. 2A/33C(2): Recovery of dues"
            ),
            commencementNote = "Check applicability based on wage threshold, workman status, and Tamil Nadu Labour Dept jurisdiction.",
            officialUrl = "https://www.tn.gov.in/"
        ),
        IndianActInfo(
            id = "rera_2016",
            title = "Real Estate (Regulation and Development) Act (RERA), 2016",
            year = "2016",
            domain = "Property & Housing",
            summary = "Protects homebuyers against builder delays, structural defects, and misrepresentation via State RERA Authorities (TNRERA in Tamil Nadu).",
            keySections = listOf(
                "Sec. 18: Return of amount and compensation for delay",
                "Sec. 31: Filing of complaints with Authority / Adjudicating Officer"
            ),
            commencementNote = "Tamil Nadu RERA (TNRERA) handles registered projects in TN & Puducherry.",
            officialUrl = "https://www.indiacode.nic.in/"
        )
    )

    val ipcBnsQuickPairs = listOf(
        IpcBnsQuickPair(
            ipc = "IPC 420",
            bns = "BNS 318(4)",
            topic = "Cheating & dishonestly inducing delivery of property",
            changeSummary = "Merged into consolidated Section 318 BNS ('Cheating'); aggravated property inducement is sub-section (4) with up to 7 years imprisonment & fine.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 406",
            bns = "BNS 316(2)",
            topic = "Criminal breach of trust",
            changeSummary = "Re-numbered as Section 316(2) BNS; maximum imprisonment increased from 3 years to 5 years, or fine, or both.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 379",
            bns = "BNS 303(2)",
            topic = "Theft",
            changeSummary = "Moved to Section 303(2) BNS; adds enhanced punishment for repeat theft and introduces community service for first-time small theft (< Rs. 5,000) upon return.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 506",
            bns = "BNS 351(2) & (3)",
            topic = "Criminal intimidation",
            changeSummary = "Mapped to Section 351 BNS: sub-section (2) covers general threats (up to 2 yrs) and (3) covers threats of death/grievous hurt/property destruction (up to 7 yrs).",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 323",
            bns = "BNS 115(2)",
            topic = "Voluntarily causing hurt",
            changeSummary = "Moved to Section 115(2) BNS; fine limit increased from Rs. 1,000 to Rs. 10,000 alongside up to 1 year imprisonment.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 354D",
            bns = "BNS 78",
            topic = "Stalking (physical & electronic)",
            changeSummary = "Mapped to Section 78 BNS with parallel gender-focused safeguards and cyber monitoring coverage.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 498A",
            bns = "BNS 85 & 86",
            topic = "Cruelty by husband or relatives",
            changeSummary = "Split into Section 85 (offence & punishment) and Section 86 (statutory definition of 'cruelty') in BNS.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        ),
        IpcBnsQuickPair(
            ipc = "IPC 499 / 500",
            bns = "BNS 356",
            topic = "Defamation",
            changeSummary = "Consolidated into Section 356 BNS; introduces community service as an alternative punishment option alongside imprisonment (up to 2 yrs) or fine.",
            sourceUrl = "https://www.ncrb.mha.gov.in/uploads/SankalanPortal/Index.html"
        )
    )

    val rightsScenarios = listOf(
        RightsScenario(
            id = "police_refusal",
            title = "Police Refusing to Register Complaint / FIR",
            tamilTitle = "காவல்துறை புகார் / FIR பதிவு செய்ய மறுத்தால்",
            isUrgentSafety = false,
            quickSummary = "Under Section 173 BNSS, 2023 (earlier Sec. 154 CrPC), police must register an FIR for cognizable offences regardless of territorial jurisdiction (Zero FIR).",
            keyRights = listOf(
                "Right to free copy of the registered FIR immediately.",
                "Right to file a Zero FIR at any police station irrespective of where the incident occurred.",
                "If refused, right to send written substance of complaint by post to Superintendent of Police / DCP (Sec. 173(4) BNSS).",
                "Right to approach Judicial Magistrate under Sec. 175(3) BNSS for direction to register & investigate."
            ),
            applicableLaws = listOf("BNSS 2023 Sec. 173 & 175(3)", "Lalita Kumari v. Govt. of UP (2014) 2 SCC 1"),
            immediateSteps = listOf(
                "Submit a written complaint and request a CSR / acknowledgment receipt.",
                "If refused, send complaint via Registered Post with AD to SP / Commissioner of Police.",
                "In Tamil Nadu, you can also log online via Tamil Nadu Police Citizen Portal."
            ),
            helplineOrAuthority = "Dial 112 (Emergency) | TN Police e-Services: eservices.tnpolice.gov.in",
            officialUrl = "https://eservices.tnpolice.gov.in/"
        ),
        RightsScenario(
            id = "online_fraud",
            title = "Online Financial Fraud / UPI Scam",
            tamilTitle = "ஆன்லைன் பண மோசடி / UPI ஏமாற்று",
            isUrgentSafety = true,
            quickSummary = "Speed is critical in financial cyber fraud — reporting within the 'Golden Hour' allows authorities to freeze disputed funds in recipient bank accounts.",
            keyRights = listOf(
                "Immediate reporting right on National Cyber Crime Helpline 1930 & cybercrime.gov.in.",
                "RBI Zero/Limited Liability rules when unauthorized electronic banking transactions are reported promptly.",
                "Right to file FIR/complaint under IT Act Sec. 66C/66D and BNS Sec. 318."
            ),
            applicableLaws = listOf("IT Act 2000 Sec. 66C, 66D", "BNS 2023 Sec. 318", "RBI Circular on Customer Protection"),
            immediateSteps = listOf(
                "Call 1930 immediately and log a complaint on cybercrime.gov.in with transaction UTR numbers.",
                "Notify your bank's fraud desk immediately in writing to freeze/block compromised instruments.",
                "Preserve screenshots, SMS alerts, URLs, and bank statements (BSA Sec. 63 digital evidence)."
            ),
            helplineOrAuthority = "National Cyber Crime Helpline: 1930 | cybercrime.gov.in",
            officialUrl = "https://cybercrime.gov.in/"
        ),
        RightsScenario(
            id = "unpaid_salary",
            title = "Employer Not Paying Salary",
            tamilTitle = "நிறுவனம் சம்பளம் வழங்காமல் இருந்தால்",
            isUrgentSafety = false,
            quickSummary = "Employees have statutory rights to timely wages and earned dues; withheld salary is primarily a civil/labour claim rather than criminal cheating unless fraud existed from the start.",
            keyRights = listOf(
                "Right to receive agreed wages on time without illegal deductions.",
                "Right to send formal written demand notice and recover arrears with interest/compensation.",
                "Right to approach Labour Commissioner, Labour Court, or Civil Court depending on role and salary."
            ),
            applicableLaws = listOf("Payment of Wages Act 1936", "TN Shops & Establishments Act 1947", "Industrial Disputes Act Sec. 33C(2)", "Indian Contract Act 1872"),
            immediateSteps = listOf(
                "Preserve offer letter, appointment order, payslips, attendance logs, and emails asking for dues.",
                "Send a formal written demand notice by email and Speed Post.",
                "File a complaint before the Assistant Commissioner of Labour (Tamil Nadu Labour Dept) or Civil Court."
            ),
            helplineOrAuthority = "Tamil Nadu Labour Department / Samadhan Portal",
            officialUrl = "https://www.tn.gov.in/"
        ),
        RightsScenario(
            id = "landlord_deposit",
            title = "Landlord Refusing Security Deposit",
            tamilTitle = "வீட்டு உரிமையாளர் முன்வைப்புத் தொகை (Advance) திருப்பித் தர மறுத்தால்",
            isUrgentSafety = false,
            quickSummary = "In Tamil Nadu, the TN Regulation of Rights & Responsibilities of Landlords and Tenants Act, 2017 governs deposit refunds and Rent Authority remedies.",
            keyRights = listOf(
                "Right to refund of security deposit upon handing over vacant possession after permitted deductions.",
                "Landlord cannot withhold full deposit for normal wear and tear.",
                "Right to approach Rent Authority / Rent Court or Civil Court."
            ),
            applicableLaws = listOf("TN Tenancy Act 2017 Sec. 11", "Indian Contract Act 1872"),
            immediateSteps = listOf(
                "Take timestamped photos/videos of property condition when handing over keys.",
                "Obtain signed key handover acknowledgment and clear electricity/water receipts.",
                "Send a formal legal notice requesting deposit refund within 15 days."
            ),
            helplineOrAuthority = "Tamil Nadu Rent Authority / District Legal Services Authority",
            officialUrl = "https://www.tnslsa.tn.gov.in/"
        ),
        RightsScenario(
            id = "domestic_violence",
            title = "Domestic Violence or Immediate Threat",
            tamilTitle = "குடும்ப வன்முறை அல்லது உடனடி அச்சுறுத்தல்",
            isUrgentSafety = true,
            quickSummary = "Your physical safety comes first. Immediate police protection, shelter, medical aid, and court protection orders are available under Indian law.",
            keyRights = listOf(
                "Right to immediate police protection and emergency medical assistance.",
                "Right to reside in the shared household (Sec. 17 & 19 DV Act).",
                "Right to Protection Orders, Monetary Relief, and Free Legal Aid."
            ),
            applicableLaws = listOf("Protection of Women from Domestic Violence Act 2005", "BNS 2023 Sec. 85/86, 115, 351"),
            immediateSteps = listOf(
                "If in immediate danger, move to a safe place and call 112 (Police) or 181 (Women Helpline).",
                "Contact a Protection Officer or One Stop Centre (Sakhi) in your district.",
                "Seek free legal aid via TNSLSA / District Legal Services Authority."
            ),
            helplineOrAuthority = "Emergency: 112 | Women Helpline: 181 | NALSA: 15100",
            officialUrl = "https://nalsa.gov.in/"
        ),
        RightsScenario(
            id = "loan_harassment",
            title = "Loan Recovery Agent Harassment",
            tamilTitle = "கடன் வசூலிப்பவர் தொல்லை / மிரட்டல்",
            isUrgentSafety = true,
            quickSummary = "RBI Fair Practices Code strictly prohibits intimidation, abusive calls, contacting friends/relatives, or odd-hour visits (allowed only 8 AM – 7 PM) by recovery agents.",
            keyRights = listOf(
                "Right against verbal abuse, threats, defamation, or privacy breach.",
                "Right to complain to the bank's Nodal Grievance Officer and RBI Ombudsman (CMS).",
                "Right to file police complaint for criminal intimidation or cyber stalking."
            ),
            applicableLaws = listOf("RBI Fair Practices Code / Recovery Agent Guidelines", "BNS 2023 Sec. 351 (Intimidation) & 356", "IT Act Sec. 66E/67"),
            immediateSteps = listOf(
                "Record call logs, threatening messages, and agent details.",
                "Escalate in writing to the lender's Grievance Redressal Officer and RBI CMS (cms.rbi.org.in).",
                "Report severe threats or morphed photos to Police / Cybercrime (1930)."
            ),
            helplineOrAuthority = "RBI Ombudsman (cms.rbi.org.in) | Cyber Helpline: 1930 | Police: 112",
            officialUrl = "https://cms.rbi.org.in/"
        ),
        RightsScenario(
            id = "consumer_fraud",
            title = "Consumer Fraud / Defective Product or Service",
            tamilTitle = "நுகர்வோர் ஏமாற்று / குறைபாடுள்ள பொருள் அல்லது சேவை",
            isUrgentSafety = false,
            quickSummary = "Consumers can claim replacement, refund, and compensation for defective goods or deficient services via online Consumer Commissions without high court fees.",
            keyRights = listOf(
                "Right to be informed, right to choose, right to seek redressal & compensation.",
                "Right to file online via e-Daakhil / National Consumer Helpline (1915)."
            ),
            applicableLaws = listOf("Consumer Protection Act, 2019", "Consumer Protection (E-Commerce) Rules, 2020"),
            immediateSteps = listOf(
                "Save invoice, warranty card, order ID, and written chats with seller.",
                "Call National Consumer Helpline 1915 or register grievance online.",
                "Send a written consumer notice before filing on e-Daakhil (within 2 years)."
            ),
            helplineOrAuthority = "National Consumer Helpline: 1915 | consumerhelpline.gov.in",
            officialUrl = "https://consumerhelpline.gov.in/"
        ),
        RightsScenario(
            id = "road_accident",
            title = "Road Accident & Motor Accident Claim",
            tamilTitle = "சாலை விபத்து மற்றும் இழப்பீடு உரிமை",
            isUrgentSafety = true,
            quickSummary = "Good Samaritans are legally protected from harassment; victims have rights to emergency treatment, FIR/DAR, and compensation before the Motor Accident Claims Tribunal (MACT).",
            keyRights = listOf(
                "Right to immediate emergency medical care; Good Samaritan protection under Sec. 134A MV Act.",
                "Right to claim compensation under Motor Vehicles Act, 1988 before MACT."
            ),
            applicableLaws = listOf("Motor Vehicles Act 1988 (Amended 2019) Sec. 134A, 166", "BNS 2023 Sec. 106, 281"),
            immediateSteps = listOf(
                "Call 108 (Ambulance) / 112 (Police) immediately.",
                "Obtain medico-legal case (MLC) copy, discharge summary, and FIR / GD entry.",
                "Preserve vehicle registration, insurance policy, and medical bills for MACT claim."
            ),
            helplineOrAuthority = "Ambulance: 108 | Emergency: 112 | Highway: 1033",
            officialUrl = "https://www.indiacode.nic.in/"
        ),
        RightsScenario(
            id = "property_dispute",
            title = "Property / Land Boundary or Title Dispute",
            tamilTitle = "சொத்து / நில எல்லை அல்லது உரிமைப் பிரச்சனை",
            isUrgentSafety = false,
            quickSummary = "Title and possession disputes are civil matters; verify Patta, Chitta, Encumbrance Certificate (EC), and registered deeds before taking legal steps.",
            keyRights = listOf(
                "Right against forcible dispossession without due process of law.",
                "Right to seek civil injunction, declaration of title, or survey demarcation."
            ),
            applicableLaws = listOf("Transfer of Property Act 1882", "Specific Relief Act 1963", "TN Survey & Boundaries Act"),
            immediateSteps = listOf(
                "Collect sale deed, parent documents, Patta/Chitta, FMB sketch, and latest EC (TNREGINET).",
                "Apply for official Taluk Surveyor measurement if boundary is disputed.",
                "Consult a civil advocate for injunction suit if trespass/construction is threatened."
            ),
            helplineOrAuthority = "TNREGINET / Revenue Taluk Office / District Legal Services Authority",
            officialUrl = "https://www.tn.gov.in/"
        ),
        RightsScenario(
            id = "cyberbullying",
            title = "Cyberbullying, Stalking or Morphing",
            tamilTitle = "இணைய மிரட்டல் / போலி கணக்கு தொல்லை",
            isUrgentSafety = true,
            quickSummary = "Online stalking, non-consensual intimate images, impersonation, and threats are punishable under IT Act and BNS.",
            keyRights = listOf(
                "Right to report abuse to cybercrime.gov.in (including anonymous women/child reporting).",
                "Right to demand platform takedown under IT Intermediary Rules, 2021."
            ),
            applicableLaws = listOf("IT Act Sec. 66C, 66D, 66E, 67", "BNS 2023 Sec. 78, 79, 351"),
            immediateSteps = listOf(
                "Take full screenshots showing URLs, handles, timestamps before blocking.",
                "Report on cybercrime.gov.in and file platform grievance.",
                "Contact local Cyber Crime Police Station or Women Helpline 181 if threatened."
            ),
            helplineOrAuthority = "Cyber Helpline: 1930 | Women Helpline: 181 | cybercrime.gov.in",
            officialUrl = "https://cybercrime.gov.in/"
        )
    )
}
