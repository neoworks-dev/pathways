package dev.neoworks.pathways.feature.navigation.geo

import dev.neoworks.pathways.core.model.GeoPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoundsTest {
    @Test
    fun boundsAroundManyPoints() {
        val box = listOf(GeoPoint(53.0, 8.8), GeoPoint(53.2, 8.7), GeoPoint(53.1, 9.0)).boundingBox()

        assertEquals(8.7, box?.west)
        assertEquals(53.0, box?.south)
        assertEquals(9.0, box?.east)
        assertEquals(53.2, box?.north)
    }

    @Test
    fun noPointsNoBounds() {
        assertNull(emptyList<GeoPoint>().boundingBox())
    }

    @Test
    fun aSinglePointIsWidenedAroundItself() {
        val box = listOf(GeoPoint(53.0, 8.8)).boundingBox(minimumSpanDegrees = 0.01)

        assertEquals(8.795, box?.west ?: 0.0, 1e-9)
        assertEquals(8.805, box?.east ?: 0.0, 1e-9)
        assertEquals(52.995, box?.south ?: 0.0, 1e-9)
        assertEquals(53.005, box?.north ?: 0.0, 1e-9)
    }

    @Test
    fun onlyTheNarrowAxisIsWidened() {
        val box = listOf(GeoPoint(53.0, 8.0), GeoPoint(53.5, 8.0)).boundingBox(minimumSpanDegrees = 0.01)

        assertEquals(53.0, box?.south)
        assertEquals(53.5, box?.north)
        assertEquals(7.995, box?.west ?: 0.0, 1e-9)
        assertEquals(8.005, box?.east ?: 0.0, 1e-9)
    }
}
