package dev.neoworks.pathways.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class GeoDistanceTest {
    private val bremen = GeoPoint(53.0793, 8.8017)
    private val hamburg = GeoPoint(53.5511, 9.9937)

    @Test
    fun samePointIsZero() {
        assertEquals(0.0, bremen.distanceMetersTo(bremen))
    }

    @Test
    fun bremenToHamburgIsAboutNinetyFiveKilometers() {
        assertEquals(95_000.0, bremen.distanceMetersTo(hamburg), absoluteTolerance = 2_000.0)
    }

    @Test
    fun isSymmetric() {
        assertEquals(bremen.distanceMetersTo(hamburg), hamburg.distanceMetersTo(bremen), absoluteTolerance = 1e-6)
    }

    @Test
    fun oneDegreeOfLatitudeIsAbout111Kilometers() {
        assertEquals(111_195.0, GeoPoint(10.0, 20.0).distanceMetersTo(GeoPoint(11.0, 20.0)), absoluteTolerance = 50.0)
    }
}
