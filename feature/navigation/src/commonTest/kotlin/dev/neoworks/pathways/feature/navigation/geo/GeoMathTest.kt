package dev.neoworks.pathways.feature.navigation.geo

import dev.neoworks.pathways.core.model.GeoPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeoMathTest {
    private val bremen = GeoPoint(53.0793, 8.8017)
    private val hamburg = GeoPoint(53.5511, 9.9937)

    @Test
    fun distanceBetweenBremenAndHamburg() {
        assertEquals(95_000.0, GeoMath.distanceMeters(bremen, hamburg), 1_500.0)
    }

    @Test
    fun distanceIsZeroForTheSamePointAndSymmetric() {
        assertEquals(0.0, GeoMath.distanceMeters(bremen, bremen), 1e-9)
        assertEquals(GeoMath.distanceMeters(bremen, hamburg), GeoMath.distanceMeters(hamburg, bremen), 1e-6)
    }

    @Test
    fun oneDegreeOfLatitudeIsAbout111Kilometres() {
        assertEquals(111_195.0, GeoMath.distanceMeters(GeoPoint(10.0, 20.0), GeoPoint(11.0, 20.0)), 5.0)
    }

    @Test
    fun bearingsPointTheCompassWay() {
        val origin = GeoPoint(53.0, 8.0)
        assertEquals(0.0, GeoMath.bearingDegrees(origin, GeoPoint(54.0, 8.0)), 0.01)
        assertEquals(180.0, GeoMath.bearingDegrees(origin, GeoPoint(52.0, 8.0)), 0.01)
        assertEquals(90.0, GeoMath.bearingDegrees(origin, GeoPoint(53.0, 8.5)), 0.5)
        assertEquals(270.0, GeoMath.bearingDegrees(origin, GeoPoint(53.0, 7.5)), 0.5)
    }

    @Test
    fun angleBetweenBearingsGoesTheShortWayRound() {
        assertEquals(20.0, GeoMath.angleBetweenDegrees(350.0, 10.0), 1e-9)
        assertEquals(170.0, GeoMath.angleBetweenDegrees(0.0, 170.0), 1e-9)
        assertEquals(180.0, GeoMath.angleBetweenDegrees(0.0, 180.0), 1e-9)
        assertEquals(0.0, GeoMath.angleBetweenDegrees(90.0, 90.0), 1e-9)
    }

    @Test
    fun projectsOntoTheMiddleOfASegment() {
        val start = GeoPoint(53.0, 8.0)
        val end = GeoPoint(53.0, 8.01)
        // 50 m north of the middle of an east-west segment.
        val point = GeoPoint(53.0 + 50.0 / 111_195.0, 8.005)

        val projection = GeoMath.project(point, start, end)

        assertEquals(0.5, projection.fraction, 0.001)
        assertEquals(50.0, projection.distanceMeters, 0.5)
        assertEquals(53.0, projection.point.latitude, 1e-6)
        assertEquals(8.005, projection.point.longitude, 1e-6)
    }

    @Test
    fun clampsToTheSegmentEnds() {
        val start = GeoPoint(53.0, 8.0)
        val end = GeoPoint(53.0, 8.01)

        val before = GeoMath.project(GeoPoint(53.0, 7.99), start, end)
        val after = GeoMath.project(GeoPoint(53.0, 8.02), start, end)

        assertEquals(0.0, before.fraction)
        assertEquals(start, before.point)
        assertEquals(1.0, after.fraction)
        assertEquals(end, after.point)
        assertTrue(before.distanceMeters > 600)
    }

    @Test
    fun aDegenerateSegmentProjectsOntoItsPoint() {
        val point = GeoPoint(53.0005, 8.0)
        val projection = GeoMath.project(point, GeoPoint(53.0, 8.0), GeoPoint(53.0, 8.0))

        assertEquals(0.0, projection.fraction)
        assertEquals(55.6, projection.distanceMeters, 0.5)
    }
}
