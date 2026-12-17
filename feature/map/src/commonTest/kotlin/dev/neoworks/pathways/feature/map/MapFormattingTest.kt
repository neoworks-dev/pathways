package dev.neoworks.pathways.feature.map

import dev.neoworks.pathways.core.map.FollowMode
import kotlin.test.Test
import kotlin.test.assertEquals

class MapFormattingTest {
    @Test
    fun theLocationButtonCyclesThroughAllModesAndBack() {
        assertEquals(FollowMode.Position, FollowMode.None.next())
        assertEquals(FollowMode.Navigation, FollowMode.Position.next())
        assertEquals(FollowMode.None, FollowMode.Navigation.next())
    }

    @Test
    fun coordinatesHaveFiveDecimals() {
        assertEquals("53.07580", coordinateText(53.0758))
        assertEquals("8.80720", coordinateText(8.8072))
        assertEquals("0.00001", coordinateText(0.00001))
    }

    @Test
    fun negativeCoordinatesKeepTheirSign() {
        assertEquals("-33.86882", coordinateText(-33.868820))
        assertEquals("-0.12750", coordinateText(-0.1275))
    }

    @Test
    fun tinyNegativeValuesAreNotMinusZero() {
        assertEquals("0.00000", coordinateText(-0.000001))
    }
}
