package dev.neoworks.pathways.feature.search

import kotlin.math.roundToInt

/** A distance rounded the way people say it: 40 m, 2.4 km, 130 km. */
internal sealed interface DistanceLabel {
    data class Meters(val value: Int) : DistanceLabel

    /** [text] has at most one decimal, written with a dot. */
    data class Kilometers(val text: String) : DistanceLabel
}

private const val METERS_PER_KILOMETER = 1000.0
private const val ROUND_TO_METERS = 10
private const val WHOLE_KILOMETERS_FROM = 10.0

internal fun distanceLabel(meters: Double): DistanceLabel {
    if (meters < METERS_PER_KILOMETER - ROUND_TO_METERS / 2) {
        val rounded = (meters / ROUND_TO_METERS).roundToInt() * ROUND_TO_METERS
        return DistanceLabel.Meters(rounded.coerceAtLeast(ROUND_TO_METERS))
    }
    val kilometers = meters / METERS_PER_KILOMETER
    if (kilometers >= WHOLE_KILOMETERS_FROM) return DistanceLabel.Kilometers(kilometers.roundToInt().toString())
    val tenths = (kilometers * 10).roundToInt()
    return DistanceLabel.Kilometers("${tenths / 10}.${tenths % 10}")
}
