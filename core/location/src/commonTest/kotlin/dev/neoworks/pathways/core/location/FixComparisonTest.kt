package dev.neoworks.pathways.core.location

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FixComparisonTest {
    private fun fix(timeMillis: Long, accuracyMeters: Float?) =
        Location(GeoPoint(53.0, 8.8), accuracyMeters, bearingDegrees = null, speedMetersPerSecond = null, timestampMillis = timeMillis)

    @Test
    fun anyFixBeatsNone() {
        assertTrue(fix(0, 10f).isBetterThan(null))
    }

    @Test
    fun aMuchNewerFixWinsEvenIfLessAccurate() {
        assertTrue(fix(3 * 60_000, 500f).isBetterThan(fix(0, 5f)))
    }

    @Test
    fun aMuchOlderFixLoses() {
        assertFalse(fix(0, 1f).isBetterThan(fix(3 * 60_000, 50f)))
    }

    @Test
    fun aMoreAccurateFixWinsEvenIfSlightlyOlder() {
        assertTrue(fix(1_000, 5f).isBetterThan(fix(2_000, 30f)))
    }

    @Test
    fun aNewerFixWinsUnlessMuchLessAccurate() {
        assertTrue(fix(2_000, 12f).isBetterThan(fix(1_000, 8f)))
        assertFalse(fix(2_000, 400f).isBetterThan(fix(1_000, 8f)))
    }

    @Test
    fun anOlderLessAccurateFixLoses() {
        assertFalse(fix(1_000, 30f).isBetterThan(fix(2_000, 8f)))
    }

    @Test
    fun unknownAccuracyIsTheWorst() {
        assertFalse(fix(2_000, null).isBetterThan(fix(1_000, 8f)))
        assertTrue(fix(2_000, 8f).isBetterThan(fix(1_000, null)))
    }
}
