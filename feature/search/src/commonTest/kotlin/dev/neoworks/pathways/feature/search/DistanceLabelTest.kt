package dev.neoworks.pathways.feature.search

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceLabelTest {
    @Test
    fun shortDistancesRoundToTenMeters() {
        assertEquals(DistanceLabel.Meters(10), distanceLabel(0.0))
        assertEquals(DistanceLabel.Meters(40), distanceLabel(43.0))
        assertEquals(DistanceLabel.Meters(350), distanceLabel(347.0))
    }

    @Test
    fun nearlyAKilometerBecomesOneKilometer() {
        assertEquals(DistanceLabel.Kilometers("1.0"), distanceLabel(996.0))
    }

    @Test
    fun mediumDistancesHaveOneDecimal() {
        assertEquals(DistanceLabel.Kilometers("2.4"), distanceLabel(2_420.0))
        assertEquals(DistanceLabel.Kilometers("9.9"), distanceLabel(9_940.0))
    }

    @Test
    fun longDistancesAreWholeKilometers() {
        assertEquals(DistanceLabel.Kilometers("95"), distanceLabel(94_800.0))
    }
}
