package com.aistudy.aistudy.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardianConsentTest {
    @Test
    fun under16NeedsConsent() {
        val age = GuardianConsent.ageFor(2012, nowYear = 2026)
        assertEquals(14, age)
        assertTrue(GuardianConsent.needsConsent(age!!))
    }

    @Test
    fun sixteenAndOverDoNotNeedConsent() {
        assertFalse(GuardianConsent.needsConsent(GuardianConsent.ageFor(2010, nowYear = 2026)!!))
        assertFalse(GuardianConsent.needsConsent(GuardianConsent.ageFor(2000, nowYear = 2026)!!))
    }

    @Test
    fun implausibleYearsAreRejected() {
        assertNull(GuardianConsent.ageFor(null))
        assertNull(GuardianConsent.ageFor(2030, nowYear = 2026))
        assertNull(GuardianConsent.ageFor(1800, nowYear = 2026))
    }

    @Test
    fun codeIsSixDigits() {
        repeat(50) { assertTrue(GuardianConsent.newCode().matches(Regex("\\d{6}"))) }
    }

    @Test
    fun onlyTheIssuedCodeIsAccepted() {
        val stored = PasswordHasher.hash("482913")
        assertTrue(GuardianConsent.codeMatches("482913", stored))
        assertTrue(GuardianConsent.codeMatches(" 482913 ", stored))
        assertFalse(GuardianConsent.codeMatches("482914", stored))
        assertFalse(GuardianConsent.codeMatches("", stored))
        assertFalse(GuardianConsent.codeMatches("482913", null))
    }
}
