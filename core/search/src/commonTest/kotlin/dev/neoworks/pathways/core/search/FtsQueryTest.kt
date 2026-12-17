package dev.neoworks.pathways.core.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FtsQueryTest {
    @Test
    fun blankInputHasNothingToSearch() {
        assertNull(ftsQuery(""))
        assertNull(ftsQuery("   "))
        assertNull(ftsQuery(" - ,"))
    }

    @Test
    fun theLastWordMatchesAsPrefix() {
        assertEquals("\"Obernstraße\" \"12\"*", ftsQuery("Obernstraße 12"))
        assertEquals("\"bre\"*", ftsQuery("bre"))
    }

    @Test
    fun operatorsAreSearchedAsText() {
        assertEquals("\"a\" \"OR\" \"b\"*", ftsQuery("a OR b"))
        assertEquals("\"name:foo\"*", ftsQuery("name:foo"))
    }

    @Test
    fun quotesAreEscaped() {
        assertEquals("\"say\" \"\"\"hi\"\"\"*", ftsQuery("say \"hi\""))
    }

    @Test
    fun extraWhitespaceIsIgnored() {
        assertEquals("\"alter\" \"hafen\"*", ftsQuery("  alter \t hafen  "))
    }
}
