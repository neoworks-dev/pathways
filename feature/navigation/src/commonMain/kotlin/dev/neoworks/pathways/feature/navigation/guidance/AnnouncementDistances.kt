package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.TravelMode

/**
 * At which distances to a maneuver each [AnnouncementStage] is spoken. The distances are a number of
 * seconds of travel at the current speed, kept within sensible limits for the travel mode: a car
 * at 100 km/h needs the early announcement 1.3 km ahead, a walker 100 m.
 */
internal data class AnnouncementDistances(val earlyMeters: Double, val approachingMeters: Double, val nowMeters: Double) {
    fun thresholdOf(stage: AnnouncementStage): Double = when (stage) {
        AnnouncementStage.Early -> earlyMeters
        AnnouncementStage.Approaching -> approachingMeters
        AnnouncementStage.Now -> nowMeters
    }

    private class Limits(
        val earliest: ClosedFloatingPointRange<Double>,
        val approaching: ClosedFloatingPointRange<Double>,
        val now: ClosedFloatingPointRange<Double>,
    )

    companion object {
        private const val EARLY_SECONDS = 45.0
        private const val APPROACHING_SECONDS = 12.0
        private const val NOW_SECONDS = 3.0

        /** Used when the device reports no speed (or a standstill): a typical urban speed of the mode, in m/s. */
        private fun typicalSpeed(mode: TravelMode): Double = when (mode) {
            TravelMode.Car -> 13.9
            TravelMode.Bike -> 4.5
            TravelMode.Foot -> 1.4
        }

        private fun limits(mode: TravelMode): Limits = when (mode) {
            TravelMode.Car -> Limits(400.0..1500.0, 100.0..400.0, 20.0..60.0)
            TravelMode.Bike -> Limits(150.0..400.0, 40.0..120.0, 12.0..30.0)
            TravelMode.Foot -> Limits(100.0..250.0, 25.0..60.0, 8.0..15.0)
        }

        /** The distances for [mode] moving at [speedMetersPerSecond] (null or about zero: a typical speed). */
        fun forSpeed(mode: TravelMode, speedMetersPerSecond: Float?): AnnouncementDistances {
            val speed = speedMetersPerSecond?.toDouble()?.takeIf { it >= MIN_MOVING_SPEED } ?: typicalSpeed(mode)
            val limits = limits(mode)
            return AnnouncementDistances(
                earlyMeters = (speed * EARLY_SECONDS).coerceIn(limits.earliest),
                approachingMeters = (speed * APPROACHING_SECONDS).coerceIn(limits.approaching),
                nowMeters = (speed * NOW_SECONDS).coerceIn(limits.now),
            )
        }

        private const val MIN_MOVING_SPEED = 0.5
    }
}
