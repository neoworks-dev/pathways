package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.TravelMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OffRouteDetectorTest {
    private val detector = OffRouteDetector(OffRouteConfig(enterMeters = 50.0, exitMeters = 30.0, confirmingFixes = 3))

    @Test
    fun staysOnRouteWhileCloseToIt() {
        repeat(10) { assertFalse(detector.update(offsetMeters = 12.0, accuracyMeters = 5f)) }
    }

    @Test
    fun needsSeveralFixesInARowBeyondTheLimit() {
        assertFalse(detector.update(80.0, 5f))
        assertFalse(detector.update(80.0, 5f))
        assertTrue(detector.update(80.0, 5f))
    }

    @Test
    fun oneStrayFixDoesNotCount() {
        assertFalse(detector.update(80.0, 5f))
        assertFalse(detector.update(80.0, 5f))
        assertFalse(detector.update(10.0, 5f))
        assertFalse(detector.update(80.0, 5f))
        assertFalse(detector.update(80.0, 5f))
    }

    @Test
    fun hysteresisKeepsItOffUntilClearlyBack() {
        repeat(3) { detector.update(80.0, 5f) }
        assertTrue(detector.isOffRoute)

        // 40 m is inside the enter limit (50) but outside the exit limit (30).
        assertTrue(detector.update(40.0, 5f))
        assertFalse(detector.update(25.0, 5f))
    }

    @Test
    fun aPositionInTheBandBetweenTheLimitsDoesNotEnterOffRoute() {
        repeat(10) { assertFalse(detector.update(45.0, 5f)) }
    }

    @Test
    fun poorAccuracyWidensTheLimits() {
        // 80 m off with 60 m accuracy: limit is 50 + 60.
        repeat(5) { assertFalse(detector.update(80.0, 60f)) }
        repeat(3) { detector.update(130.0, 60f) }
        assertTrue(detector.isOffRoute)
    }

    @Test
    fun theAccuracySlackIsCapped() {
        // A claimed accuracy of 5 km must not make everything on-route.
        repeat(3) { detector.update(400.0, 5000f) }
        assertTrue(detector.isOffRoute)
    }

    @Test
    fun walkersGetTighterLimitsThanCars() {
        val car = OffRouteConfig.forMode(TravelMode.Car)
        val foot = OffRouteConfig.forMode(TravelMode.Foot)

        assertTrue(foot.enterMeters < car.enterMeters)
        listOf(car, foot, OffRouteConfig.forMode(TravelMode.Bike)).forEach { assertTrue(it.exitMeters < it.enterMeters) }
        assertEquals(3, foot.confirmingFixes)
    }
}
