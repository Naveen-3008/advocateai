package com.example

import com.example.ai.IndianLegalRagEngine
import com.example.ai.QueryComplexity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun rag_scopesTamilNaduTenancyStatuteByJurisdiction() {
        val tnResult = IndianLegalRagEngine.retrieveRelevantLaw(
            query = "My landlord refused to return my rental security deposit",
            jurisdiction = "Tamil Nadu"
        )
        assertTrue(tnResult.tamilNaduApplied)
        assertTrue(tnResult.promptContextBlock.contains("TNRRRLT"))
        assertTrue(tnResult.sources.any { it.domain == "tn.gov.in" })

        val mhResult = IndianLegalRagEngine.retrieveRelevantLaw(
            query = "My landlord refused to return my rental security deposit",
            jurisdiction = "Maharashtra"
        )
        assertFalse(mhResult.tamilNaduApplied)
        assertFalse(mhResult.promptContextBlock.contains("TNRRRLT"))
        assertTrue(mhResult.promptContextBlock.contains("Transfer of Property Act"))
    }

    @Test
    fun rag_includesBnsVsIpcAndCivilVsCriminalDistinction() {
        val fraudResult = IndianLegalRagEngine.retrieveRelevantLaw(
            query = "Someone cheated me in an online UPI scam before or after July 2024",
            jurisdiction = "All India"
        )
        assertTrue(fraudResult.promptContextBlock.contains("BNS 2023 Sec. 318"))
        assertTrue(fraudResult.promptContextBlock.contains("IPC Sec. 415/420"))
        assertTrue(fraudResult.sources.any { it.url.contains("indiacode.nic.in") })

        val salaryResult = IndianLegalRagEngine.retrieveRelevantLaw(
            query = "Employer withheld salary and full and final settlement",
            jurisdiction = "Karnataka"
        )
        assertTrue(salaryResult.promptContextBlock.contains("Payment of Wages Act"))
        assertTrue(salaryResult.promptContextBlock.contains("NOT criminal cheating"))
    }

    @Test
    fun queryClassifier_routesSimpleFollowupsToFastAndLegalResearchToComplex() {
        assertEquals(
            QueryComplexity.SIMPLE_FAST,
            IndianLegalRagEngine.classifyQueryComplexity("Hello, what can you help with?", hasAttachment = false)
        )
        assertEquals(
            QueryComplexity.SIMPLE_FAST,
            IndianLegalRagEngine.classifyQueryComplexity("Explain simply please", hasAttachment = false)
        )
        assertEquals(
            QueryComplexity.COMPLEX_RESEARCH,
            IndianLegalRagEngine.classifyQueryComplexity("Police refused to register FIR for theft, which BNSS section applies?", hasAttachment = false)
        )
        assertEquals(
            QueryComplexity.COMPLEX_RESEARCH,
            IndianLegalRagEngine.classifyQueryComplexity("Review this", hasAttachment = true)
        )
    }

    @Test
    fun emergencyDetector_surfacesCorrectHelplines() {
        val arrestAlert = IndianLegalRagEngine.detectEmergencyContext("Police took my brother into custody today")
        assertNotNull(arrestAlert)
        assertTrue(arrestAlert!!.helplines.any { it.first == "112" })
        assertTrue(arrestAlert.helplines.any { it.first == "15100" })

        val cyberAlert = IndianLegalRagEngine.detectEmergencyContext("Money deducted via UPI phishing OTP scam")
        assertNotNull(cyberAlert)
        assertTrue(cyberAlert!!.helplines.any { it.first == "1930" })

        val dvAlert = IndianLegalRagEngine.detectEmergencyContext("Domestic violence threat at home")
        assertNotNull(dvAlert)
        assertTrue(dvAlert!!.helplines.any { it.first == "181" })

        val routineAlert = IndianLegalRagEngine.detectEmergencyContext("How do I apply for RTI online?")
        assertNull(routineAlert)
    }

    @Test
    fun languages_supportAll12IndianLanguagesWithBcp47AndUrduRtl() {
        val expectedCodes = listOf(
            "EN", "TA", "HI", "TE", "KN", "ML", "BN", "MR", "GU", "PA", "OR", "UR"
        )
        val actualCodes = com.example.model.NyayaLanguage.entries.map { it.code }
        expectedCodes.forEach { code ->
            assertTrue("Missing language code: $code", code in actualCodes)
            val lang = com.example.model.NyayaLanguage.fromCode(code)
            assertEquals(code, lang.code)
            assertTrue("Missing BCP-47 tag for $code", lang.bcp47.endsWith("-IN"))
            assertTrue("Missing native label for $code", lang.nativeLabel.isNotBlank())
        }
        assertTrue(com.example.model.NyayaLanguage.UR.isRtl)
        assertFalse(com.example.model.NyayaLanguage.EN.isRtl)
        assertEquals(
            com.example.model.NyayaLanguage.EN,
            com.example.model.NyayaLanguage.fromCode("UNKNOWN_CODE")
        )
    }

    @Test
    fun localizedStrings_nonBlankForEveryLanguage() {
        com.example.model.NyayaLanguage.entries.forEach { lang ->
            val s = com.example.ui.localizedStrings(lang)
            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.navAsk.isNotBlank())
            assertTrue(s.navMatters.isNotBlank())
            assertTrue(s.navHelp.isNotBlank())
            assertTrue(s.navProfile.isNotBlank())
            assertTrue(s.quickAnswer.isNotBlank())
            assertTrue(s.legalResearch.isNotBlank())
            assertTrue(s.takePhoto.isNotBlank())
            assertTrue(s.choosePhotos.isNotBlank())
            assertTrue(s.uploadDocument.isNotBlank())
        }
    }

    @Test
    fun responseMode_defaultsToQuickAnswerAndParsesLegalResearch() {
        assertEquals(
            com.example.model.ResponseMode.QUICK_ANSWER,
            com.example.model.ResponseMode.fromCode(null)
        )
        assertEquals(
            com.example.model.ResponseMode.QUICK_ANSWER,
            com.example.model.ResponseMode.fromCode("UNKNOWN")
        )
        assertEquals(
            com.example.model.ResponseMode.LEGAL_RESEARCH,
            com.example.model.ResponseMode.fromCode("LEGAL_RESEARCH")
        )
        assertEquals(
            com.example.model.ResponseMode.QUICK_ANSWER,
            com.example.model.ResponseMode.fromCode("QUICK_ANSWER")
        )
    }
}
