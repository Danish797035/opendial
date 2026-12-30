package com.danish.opendial.util

import com.danish.opendial.data.ContactItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9MatcherTest {

    private val sampleContacts = listOf(
        ContactItem(1L, "Mom", "+91 98765 43210", "9876543210"),
        ContactItem(2L, "Danish Khan", "9123456789", "9123456789"),
        ContactItem(3L, "Rahul Sharma", "+91 88888 12345", "8888812345"),
        ContactItem(4L, "Office Support", "1800123456", "1800123456"),
        ContactItem(5L, "Duplicate Mom", "09876543210", "9876543210")
    )

    @Test
    fun matchesNameByT9Prefix() {
        val matches = T9Matcher.search("666", sampleContacts)
        assertEquals(1, matches.size)
        assertEquals("Mom", matches.first().contact.name)
        assertEquals(T9Matcher.Reason.NAME_PREFIX, matches.first().matchReason)
    }

    @Test
    fun matchesWordInitials() {
        val matches = T9Matcher.search("35", sampleContacts)
        assertTrue(matches.any { it.contact.name == "Danish Khan" && it.matchReason == T9Matcher.Reason.NAME_INITIALS })
    }

    @Test
    fun matchesSecondaryWordPrefix() {
        val matches = T9Matcher.search("5426", sampleContacts) // KHAN
        assertEquals("Danish Khan", matches.first().contact.name)
        assertEquals(T9Matcher.Reason.NAME_WORD_PREFIX, matches.first().matchReason)
    }

    @Test
    fun ranksExactAndPrefixNumbersAheadOfSubstringAndDeduplicates() {
        val matches = T9Matcher.search("9876543210", sampleContacts)
        assertEquals(1, matches.size)
        assertEquals(T9Matcher.Reason.EXACT_NUMBER, matches.first().matchReason)

        val sub = T9Matcher.search("1234", sampleContacts)
        assertTrue(sub.any { it.contact.name == "Danish Khan" })
        assertTrue(sub.any { it.contact.name == "Rahul Sharma" })
    }

    @Test
    fun ignoresQueriesShorterThanTwoDigits() {
        assertTrue(T9Matcher.search("", sampleContacts).isEmpty())
        assertTrue(T9Matcher.search("9", sampleContacts).isEmpty())
    }
}
