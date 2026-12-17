package dev.neoworks.pathways.tools.regionbuilder.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NodeCoordinatesTest {
    @Test
    fun `only requested nodes are remembered`() {
        val coordinates = NodeCoordinates()
        coordinates.request(30)
        coordinates.request(10)
        coordinates.request(30)
        coordinates.freeze()

        coordinates.put(10, 53.5, 8.25)
        coordinates.put(20, 1.0, 1.0)
        coordinates.put(30, -33.9, 151.2)

        val ten = assertNotNull(coordinates[10])
        assertEquals(53.5, ten.latitude, 1e-7)
        assertEquals(8.25, ten.longitude, 1e-7)
        assertEquals(-33.9, assertNotNull(coordinates[30]).latitude, 1e-7)
        assertNull(coordinates[20])
    }

    @Test
    fun `requested nodes that never appear have no coordinates`() {
        val coordinates = NodeCoordinates()
        coordinates.request(5)
        coordinates.freeze()

        assertNull(coordinates[5])
    }

    @Test
    fun `an empty request set works`() {
        val coordinates = NodeCoordinates()
        coordinates.freeze()

        coordinates.put(1, 1.0, 1.0)
        assertNull(coordinates[1])
    }
}
