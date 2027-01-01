package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamShieldTest {

    @Test
    fun normalizeRuleKeepsValidDigitPrefixWithWildcard() {
        assertEquals("140*", SpamShield.normalizeRule("140"))
        assertEquals("91140*", SpamShield.normalizeRule("+91 140-*"))
        assertEquals("", SpamShield.normalizeRule("12"))
        assertEquals("", SpamShield.normalizeRule("   "))
    }

    @Test
    fun matchesPrefixAcrossCountryCodeAndTrunkZero() {
        assertTrue(SpamShield.matchesRule("+911408881234", "140*"))
        assertTrue(SpamShield.matchesRule("01408881234", "140*"))
        assertTrue(SpamShield.matchesRule("1408881234", "140*"))
        assertFalse(SpamShield.matchesRule("9876543210", "140*"))
    }

    @Test
    fun exactBlockAlwaysBeatsVipBypass() {
        val decision = SpamShield.evaluate(
            normalizedKey = "9876543210",
            rawNumber = "+919876543210",
            blockedNumbers = setOf("9876543210"),
            blockedPrefixes = listOf("987*"),
            blockPrivateNumbers = false,
            vipBypassSpamShield = true,
            isVip = true,
            isKnownContact = true,
            profileRejectAll = true,
            profileRejectUnknown = true
        )
        assertEquals(SpamShield.Decision.REJECT_BLOCKED_NUMBER, decision)
    }

    @Test
    fun vipBypassesPrefixAndProfileRejectsWhenEnabled() {
        val decision = SpamShield.evaluate(
            normalizedKey = "1409998888",
            rawNumber = "+911409998888",
            blockedNumbers = emptySet(),
            blockedPrefixes = listOf("140*"),
            blockPrivateNumbers = false,
            vipBypassSpamShield = true,
            isVip = true,
            isKnownContact = true,
            profileRejectAll = true,
            profileRejectUnknown = true
        )
        assertEquals(SpamShield.Decision.ALLOW_VIP, decision)
    }

    @Test
    fun blocksPrivateAndPrefixRulesWhenNotVip() {
        val priv = SpamShield.evaluate(
            normalizedKey = "",
            rawNumber = "",
            blockedNumbers = emptySet(),
            blockedPrefixes = emptyList(),
            blockPrivateNumbers = true,
            vipBypassSpamShield = true,
            isVip = false,
            isKnownContact = false,
            profileRejectAll = false,
            profileRejectUnknown = false
        )
        assertEquals(SpamShield.Decision.REJECT_PRIVATE, priv)

        val spam = SpamShield.evaluate(
            normalizedKey = "1409998888",
            rawNumber = "+911409998888",
            blockedNumbers = emptySet(),
            blockedPrefixes = listOf("140*"),
            blockPrivateNumbers = false,
            vipBypassSpamShield = true,
            isVip = false,
            isKnownContact = false,
            profileRejectAll = false,
            profileRejectUnknown = false
        )
        assertEquals(SpamShield.Decision.REJECT_PREFIX_RULE, spam)
    }

    @Test
    fun emergencyAlwaysAllowedAndForeignNumbersNotBlockedByLocalPrefix() {
        val emergency = SpamShield.evaluate(
            normalizedKey = "112",
            rawNumber = "112",
            blockedNumbers = setOf("112"),
            blockedPrefixes = listOf("112*"),
            blockPrivateNumbers = true,
            vipBypassSpamShield = false,
            isVip = false,
            isKnownContact = false,
            profileRejectAll = true,
            profileRejectUnknown = true,
            isEmergency = true
        )
        assertEquals(SpamShield.Decision.ALLOW, emergency)
        assertFalse(SpamShield.matchesRule("+14045551234", "140*"))
        assertFalse(SpamShield.matchesRule("+18005551234", "1800*"))

        val anon = SpamShield.evaluate(
            normalizedKey = "Anonymous",
            rawNumber = "Anonymous",
            blockedNumbers = emptySet(),
            blockedPrefixes = emptyList(),
            blockPrivateNumbers = true,
            vipBypassSpamShield = true,
            isVip = false,
            isKnownContact = false,
            profileRejectAll = false,
            profileRejectUnknown = false
        )
        assertEquals(SpamShield.Decision.REJECT_PRIVATE, anon)
    }
}
