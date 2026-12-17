package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.GeoPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettlementIndexTest {
    private val bremen = Settlement("Bremen", GeoPoint(53.0793, 8.8017))
    private val oldenburg = Settlement("Oldenburg", GeoPoint(53.1435, 8.2146))
    private val index = SettlementIndex(listOf(bremen, oldenburg))

    @Test
    fun `finds the nearest settlement`() {
        assertEquals("Bremen", index.nearest(GeoPoint(53.10, 8.85))?.name)
        assertEquals("Oldenburg", index.nearest(GeoPoint(53.15, 8.25))?.name)
    }

    @Test
    fun `finds nothing far away from any settlement`() {
        assertNull(index.nearest(GeoPoint(48.1, 11.5)))
    }

    @Test
    fun `respects the maximum distance`() {
        assertNull(index.nearest(GeoPoint(53.2793, 8.8017), maxDistanceMeters = 5_000.0))
        assertEquals("Bremen", index.nearest(GeoPoint(53.2793, 8.8017), maxDistanceMeters = 25_000.0)?.name)
    }

    @Test
    fun `works without settlements`() {
        assertNull(SettlementIndex(emptyList()).nearest(GeoPoint(53.0, 8.0)))
    }
}
