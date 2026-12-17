package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.TravelMode

/**
 * How far from the route a position may be before it counts as off it. Entering needs more than
 * leaving ([enterMeters] against [exitMeters]) so a position hovering at the edge does not flip back
 * and forth, and [confirmingFixes] fixes in a row, so one stray GPS fix does not trigger a reroute.
 */
internal data class OffRouteConfig(val enterMeters: Double, val exitMeters: Double, val confirmingFixes: Int) {
    companion object {
        // Roads are wider and GPS drifts more at speed, so cars get the most slack.
        fun forMode(mode: TravelMode): OffRouteConfig = when (mode) {
            TravelMode.Car -> OffRouteConfig(enterMeters = 50.0, exitMeters = 30.0, confirmingFixes = 3)
            TravelMode.Bike -> OffRouteConfig(enterMeters = 35.0, exitMeters = 22.0, confirmingFixes = 3)
            TravelMode.Foot -> OffRouteConfig(enterMeters = 30.0, exitMeters = 20.0, confirmingFixes = 3)
        }
    }
}

/**
 * Decides from the distance of each fix to the route whether the traveller has left the route. A poor
 * GPS accuracy widens both limits by that accuracy, since the offset is then mostly noise.
 */
internal class OffRouteDetector(private val config: OffRouteConfig) {
    private var farFixes = 0

    /** True once the traveller is confirmed off the route, until a fix is clearly back on it. */
    var isOffRoute: Boolean = false
        private set

    /** Feeds one fix: its [offsetMeters] from the route and the reported [accuracyMeters]. Returns [isOffRoute]. */
    fun update(offsetMeters: Double, accuracyMeters: Float?): Boolean {
        val slack = (accuracyMeters?.toDouble() ?: 0.0).coerceIn(0.0, MAX_ACCURACY_SLACK_METERS)
        if (isOffRoute) {
            if (offsetMeters < config.exitMeters + slack) {
                isOffRoute = false
                farFixes = 0
            }
        } else {
            farFixes = if (offsetMeters > config.enterMeters + slack) farFixes + 1 else 0
            if (farFixes >= config.confirmingFixes) isOffRoute = true
        }
        return isOffRoute
    }

    private companion object {
        const val MAX_ACCURACY_SLACK_METERS = 100.0
    }
}
