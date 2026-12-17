package dev.neoworks.pathways.feature.navigation.ui

import kotlin.math.roundToInt

/** A distance as shown on screen: metres up to a kilometre, then kilometres. See [displayDistance]. */
internal sealed interface DistanceText {
    data class Meters(val meters: Int) : DistanceText

    /** [tenths] of a kilometre: 12 is 1.2 km; from 10 km upwards it is a multiple of 10 (whole kilometres). */
    data class Kilometers(val tenths: Int) : DistanceText {
        /** "1.2", "12" or "2", with [decimalSeparator] between the digits. */
        fun format(decimalSeparator: String): String = formatTenths(tenths, decimalSeparator)
    }
}

/** 12 tenths as "1.2"; whole numbers without a decimal. */
internal fun formatTenths(tenths: Int, decimalSeparator: String): String {
    val whole = tenths / TENTHS_PER_KILOMETER
    val fraction = tenths % TENTHS_PER_KILOMETER
    return if (fraction == 0) whole.toString() else "$whole$decimalSeparator$fraction"
}

/** A duration as shown on screen. See [displayDuration]. */
internal sealed interface DurationText {
    data object LessThanAMinute : DurationText

    data class Minutes(val minutes: Int) : DurationText

    data class Hours(val hours: Int, val minutes: Int) : DurationText
}

private const val TENTHS_PER_KILOMETER = 10
private const val METERS_PER_KILOMETER = 1000.0
private const val METERS_PER_TENTH = 100.0
private const val ROUND_TO_TEN = 10
private const val SECONDS_PER_MINUTE = 60.0
private const val MINUTES_PER_HOUR = 60
private const val HALF_MINUTE_SECONDS = 30.0
private const val WHOLE_KILOMETERS_FROM_TENTHS = 100

/**
 * Rounds a distance for display: to 10 m below a kilometre, to 100 m below 10 km, and to whole kilometres
 * beyond, because more digits would be false precision for a moving traveller.
 */
internal fun displayDistance(meters: Double): DistanceText {
    val clamped = meters.coerceAtLeast(0.0)
    if (clamped < METERS_PER_KILOMETER - ROUND_TO_TEN / 2) return DistanceText.Meters((clamped / ROUND_TO_TEN).roundToInt() * ROUND_TO_TEN)
    val tenths = (clamped / METERS_PER_TENTH).roundToInt()
    return DistanceText.Kilometers(
        if (tenths >=
            WHOLE_KILOMETERS_FROM_TENTHS
        ) {
            (tenths / TENTHS_PER_KILOMETER.toDouble()).roundToInt() * TENTHS_PER_KILOMETER
        } else {
            tenths
        },
    )
}

/** Rounds a duration to whole minutes; under half a minute is "less than a minute". */
internal fun displayDuration(seconds: Double): DurationText {
    if (seconds < HALF_MINUTE_SECONDS) return DurationText.LessThanAMinute
    val totalMinutes = (seconds / SECONDS_PER_MINUTE).roundToInt().coerceAtLeast(1)
    return if (totalMinutes <
        MINUTES_PER_HOUR
    ) {
        DurationText.Minutes(totalMinutes)
    } else {
        DurationText.Hours(
            totalMinutes / MINUTES_PER_HOUR,
            totalMinutes % MINUTES_PER_HOUR,
        )
    }
}

/** A distance as spoken, from the already rounded metres of the announcement. See [spokenDistance]. */
internal sealed interface SpokenDistance {
    data class Meters(val meters: Int) : SpokenDistance

    data class WholeKilometers(val kilometers: Int) : SpokenDistance

    /** [tenths] of a kilometre, not a multiple of 10: 12 is "1.2 kilometers". */
    data class Kilometers(val tenths: Int) : SpokenDistance
}

internal fun spokenDistance(meters: Int): SpokenDistance {
    if (meters < METERS_PER_KILOMETER) return SpokenDistance.Meters(meters)
    val tenths = (meters / METERS_PER_TENTH).roundToInt()
    return if (tenths % TENTHS_PER_KILOMETER ==
        0
    ) {
        SpokenDistance.WholeKilometers(tenths / TENTHS_PER_KILOMETER)
    } else {
        SpokenDistance.Kilometers(tenths)
    }
}
