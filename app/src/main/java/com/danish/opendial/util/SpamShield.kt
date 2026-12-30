package com.danish.opendial.util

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
        return if (digits.endsWith("*")) digits else "$digits*"
    }

    /**
     * Checks whether [number] matches a prefix rule (with or without trailing `*`).
     * Handles Indian country-code/trunk prefixes (+91 / 0) automatically when rule has no country code.
     */
    fun matchesRule(number: String, rawRule: String): Boolean {
        val digits = number.filter { it.isDigit() }
        val prefix = rawRule.trim().filter { it.isDigit() }
        if (digits.isEmpty() || prefix.length < 3) return false
        if (digits.startsWith(prefix)) return true
        // Strip leading country code (e.g. 91) or trunk 0 when comparing a local prefix rule.
        val withoutTrunkZero = digits.trimStart('0')
        if (withoutTrunkZero.startsWith(prefix)) return true
        if (digits.length > 10) {
            val localTen = digits.takeLast(10)
            if (localTen.startsWith(prefix)) return true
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
        profileRejectUnknown: Boolean
    ): Decision {
        // Explicit exact block always wins so a user can block any specific number.
        if (normalizedKey.isNotEmpty() && normalizedKey in blockedNumbers) {
            return Decision.REJECT_BLOCKED_NUMBER
        }

        // VIP contacts (favourites) bypass spam rules and profile rejects when enabled.
        if (vipBypassSpamShield && isVip) {
            return Decision.ALLOW_VIP
        }

        if (normalizedKey.isEmpty()) {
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
