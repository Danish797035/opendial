package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactSectionsTest {

    @Test
    fun latinNamesMapToUppercaseLetterSections() {
        assertEquals("A", ContactSections.sectionKey("aarav"))
        assertEquals("Z", ContactSections.sectionKey("Zoya"))
        assertEquals("E", ContactSections.sectionKey("  élan"))
    }

    @Test
    fun numbersSymbolsAndNonLatinNamesGoToOther() {
        assertEquals("#", ContactSections.sectionKey("198"))
        assertEquals("#", ContactSections.sectionKey("+91 98765 43210"))
        assertEquals("#", ContactSections.sectionKey("123 Mohan"))
        assertEquals("#", ContactSections.sectionKey("(Home)"))
        assertEquals("#", ContactSections.sectionKey(""))
        assertEquals("#", ContactSections.sectionKey("  "))
        assertEquals("#", ContactSections.sectionKey("अमन"))
    }

    @Test
    fun sectionsRunAtoZWithOtherLastAndNamesSortedInside() {
        val names = listOf("Zoya", "198", "aarav", "Zed", "123 Mohan", "12345", "élan", "Mohan", "+91 90000 00000")
        val sections = ContactSections.grouped(names) { it }

        assertEquals(
            listOf(
                "A" to listOf("aarav"),
                "E" to listOf("élan"),
                "M" to listOf("Mohan"),
                "Z" to listOf("Zed", "Zoya"),
                "#" to listOf("+91 90000 00000", "123 Mohan", "12345", "198")
            ),
            sections
        )
    }

    @Test
    fun onlyOtherProducesASingleLastSection() {
        val sections = ContactSections.grouped(listOf("198", "100", "+91")) { it }
        assertEquals(listOf("#"), sections.map { it.first })
        assertEquals(listOf("+91", "100", "198"), sections.first().second)
    }
}
