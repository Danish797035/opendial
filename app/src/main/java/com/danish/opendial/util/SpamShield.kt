package com.danish.opendial.util

import java.util.Locale

/**
 * Pure-Kotlin offline call screening policy engine.
 * Evaluates exact blocked numbers, prefix/wildcard spam rules (e.g. "140*", "+91140"),
 * private/withheld callers, VIP bypass, and active profile actions without network access.
 */
object SpamShield {

    enum class Decision(val reject: Boolean, val reason: String) {
        ALLOW(false, "allowed"),
        ALLOW_VIP(false, "vip_bypass"),
        REJECT_BLOCKED_NUMBER(true, "blocked_number"),
        REJECT_PREFIX_RULE(true, "blocked_prefix"),
        REJECT_PRIVATE(true, "private_number"),
        REJECT_PROFILE_ALL(true, "profile_reject_all"),
        REJECT_PROFILE_UNKNOWN(true, "profile_reject_unknown")
    }

    private val PRIVATE_LABELS: Set<String> = setOf("anonymous", "restricted", "private", "unknown")

    /** Common Indian/global telemarketer prefix presets offered as one-tap local rules. */
    val PRESET_RULES: List<Pair<String, String>> = listOf(
        "140*" to "Telemarketers (140)",
        "1600*" to "Service / BFSI (1600)",
        "1800*" to "Toll-free calls (1800)"
    )

    /** Normalizes a user-entered rule such as "+91 140-*" or "140*" -> "91140*" / "140*". */
    fun normalizeRule(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 3) return ""
        return "$digits*"
    }

    /**
     * Checks whether [number] matches a prefix rule (with or without trailing `*`).
     * Handles Indian country-code/trunk prefixes (+91 / 0) automatically when rule has no country code,
     * without letting local rules falsely block foreign international numbers (e.g. +1 404..., +1 800...).
     */
    fun matchesRule(number: String, rawRule: String): Boolean {
        val trimmedNumber = number.trim()
        val trimmedRule = rawRule.trim()
        val digits = trimmedNumber.filter { it.isDigit() }
        val prefix = trimmedRule.filter { it.isDigit() }
        if (digits.isEmpty() || prefix.length < 3) return false

        val isIntlNumber = trimmedNumber.startsWith("+") || digits.startsWith("00")
        if (isIntlNumber) {
            val intlDigits = if (digits.startsWith("00")) digits.substring(2) else digits
            if (intlDigits.isEmpty()) return false
            if (trimmedRule.startsWith("+") || trimmedRule.startsWith("00")) {
                val intlPrefix = if (trimmedRule.startsWith("00")) prefix.substring(2) else prefix
                return intlPrefix.length >= 3 && intlDigits.startsWith(intlPrefix)
            }
            if (intlDigits.length == 12 && intlDigits.startsWith("91")) {
                return intlDigits.startsWith(prefix) || intlDigits.substring(2).startsWith(prefix)
            }
            return false
        }

        if (digits.startsWith(prefix)) return true
        // Strip only local trunk 0 (11 digits) or Indian 91 prefix (12 digits).
        if (digits.length == 11 && digits.startsWith("0") && digits.substring(1).startsWith(prefix)) {
            return true
        }
        if (digits.length == 12 && digits.startsWith("91") && digits.substring(2).startsWith(prefix)) {
            return true
        }
        return false
    }

    fun evaluate(
        normalizedKey: String,
        rawNumber: String,
        blockedNumbers: Set<String>,
        blockedPrefixes: List<String>,
        blockPrivateNumbers: Boolean,
        vipBypassSpamShield: Boolean,
        isVip: Boolean,
        isKnownContact: Boolean,
        profileRejectAll: Boolean,
        profileRejectUnknown: Boolean,
        isEmergency: Boolean = false,
        isPrivateOverride: Boolean = false
    ): Decision {
        // Never block emergency calls under any rule or profile.
        if (isEmergency) {
            return Decision.ALLOW
        }

        val isPrivate = isPrivateOverride ||
            normalizedKey.isEmpty() ||
            rawNumber.trim().lowercase(Locale.ROOT) in PRIVATE_LABELS

        // Explicit exact block always wins so a user can block any specific number.
        if (!isPrivate && normalizedKey in blockedNumbers) {
            return Decision.REJECT_BLOCKED_NUMBER
        }

        // VIP contacts (favourites) bypass spam rules and profile rejects when enabled.
        if (vipBypassSpamShield && isVip) {
            return Decision.ALLOW_VIP
        }

        if (isPrivate) {
            return if (blockPrivateNumbers) Decision.REJECT_PRIVATE else Decision.ALLOW
        }

        if (blockedPrefixes.any { matchesRule(rawNumber, it) }) {
            return Decision.REJECT_PREFIX_RULE
        }

        if (profileRejectAll) {
            return Decision.REJECT_PROFILE_ALL
        }

        if (profileRejectUnknown && !isKnownContact) {
            return Decision.REJECT_PROFILE_UNKNOWN
        }

        return Decision.ALLOW
    }
}
