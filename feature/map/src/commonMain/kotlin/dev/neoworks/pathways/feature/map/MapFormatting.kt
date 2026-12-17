package dev.neoworks.pathways.feature.map

import dev.neoworks.pathways.core.map.FollowMode
import kotlin.math.abs
import kotlin.math.roundToLong

private const val COORDINATE_DECIMAL_PLACES = 5
private const val COORDINATE_SCALE = 100_000L

/** The my-location button steps through the modes: free, centered on the user, following the heading, free again. */
internal fun FollowMode.next(): FollowMode = when (this) {
    FollowMode.None -> FollowMode.Position
    FollowMode.Position -> FollowMode.Navigation
    FollowMode.Navigation -> FollowMode.None
}

/** `53.07580`: latitude or longitude with five decimals (about a meter), written the same in every locale. */
internal fun coordinateText(degrees: Double): String {
    val scaled = (abs(degrees) * COORDINATE_SCALE).roundToLong()
    val sign = if (degrees < 0 && scaled != 0L) "-" else ""
    val fraction = (scaled % COORDINATE_SCALE).toString().padStart(COORDINATE_DECIMAL_PLACES, '0')
    return "$sign${scaled / COORDINATE_SCALE}.$fraction"
}
