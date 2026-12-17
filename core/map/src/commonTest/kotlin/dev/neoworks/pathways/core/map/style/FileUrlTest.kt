package dev.neoworks.pathways.core.map.style

import kotlin.test.Test
import kotlin.test.assertEquals

class FileUrlTest {
    @Test
    fun absolutePathBecomesThreeSlashUrl() {
        assertEquals("file:///data/user/0/app/regions/europe/map.pmtiles", fileUrl("/data/user/0/app/regions/europe/map.pmtiles"))
    }

    @Test
    fun spacesAndNonAsciiAreEncodedButSeparatorsStay() {
        assertEquals("file:///Library/Application%20Support/regions/k%C3%B6ln", fileUrl("/Library/Application Support/regions/köln"))
    }
}
