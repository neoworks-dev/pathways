package dev.neoworks.pathways.feature.navigation.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.TravelMode

/**
 * The icons of the navigation screens: simple line drawings on a 24 by 24 grid, written as SVG path data
 * and drawn with a rounded 2-unit stroke so they sit with the design system's own glyphs. Tinted by the caller.
 */
internal object NavigationIcons {
    val Back = icon("Back", "M15 5l-7 7 7 7")
    val Close = icon("Close", "M6 6l12 12M18 6L6 18")
    val ChevronDown = icon("ChevronDown", "M6 9l6 6 6-6")
    val ChevronUp = icon("ChevronUp", "M6 15l6-6 6 6")
    val Recenter = icon("Recenter", "M12 8.5a3.5 3.5 0 1 1 0 7 3.5 3.5 0 0 1 0-7zM12 3v3M12 18v3M3 12h3M18 12h3")
    val VolumeOn = icon("VolumeOn", "M4 9.5v5h4l5 4v-13l-5 4zM16.5 9a4 4 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11")
    val VolumeOff = icon("VolumeOff", "M4 9.5v5h4l5 4v-13l-5 4zM17 9.5l5 5M22 9.5l-5 5")

    val Car = icon("Car", "M5 17v-5l2-5h10l2 5v5M5 12h14M5 17h3M16 17h3M8.5 14.5h.01M15.5 14.5h.01")
    val Bike = icon(
        "Bike",
        "M9 17a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0M22 17a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0M5.5 17l3.5-8h6l3.5 8M9 9l3.5 8M8 6.5h2.5",
    )
    val Foot = icon(
        "Foot",
        "M13.2 4.6a1.4 1.4 0 1 1-2.8 0a1.4 1.4 0 1 1 2.8 0M11.8 8.5l-1.3 4.7 2.9 2.8v5M10.5 13.2L8 15M11.8 8.5l3.2 2.2 2.2.5M13.4 16l2.4 4.4",
    )

    private val maneuverIcons: Map<Maneuver, ImageVector> = mapOf(
        Maneuver.Depart to icon("Depart", "M12 3l7 17-7-4-7 4z"),
        Maneuver.Continue to icon("Continue", "M12 21V5M6.5 10.5L12 5l5.5 5.5"),
        Maneuver.SlightLeft to icon("SlightLeft", "M16 21v-6l-8-8M8 13V7h6"),
        Maneuver.Left to icon("Left", "M17 21v-9a3 3 0 0 0-3-3H6M9.5 5.5L6 9l3.5 3.5"),
        Maneuver.SharpLeft to icon("SharpLeft", "M19 21V8l-9 9M10 11v6h6"),
        Maneuver.SlightRight to icon("SlightRight", "M8 21v-6l8-8M16 13V7h-6"),
        Maneuver.Right to icon("Right", "M7 21v-9a3 3 0 0 1 3-3h8M14.5 5.5L18 9l-3.5 3.5"),
        Maneuver.SharpRight to icon("SharpRight", "M5 21V8l9 9M14 11v6H8"),
        Maneuver.UTurn to icon("UTurn", "M7 21V9a5 5 0 0 1 10 0v6M13.5 11.5L17 15l3.5-3.5"),
        Maneuver.KeepLeft to icon("KeepLeft", "M12 21v-7l-5-5M7 15V9h6", "M12 14l5-5", otherBranch = true),
        Maneuver.KeepRight to icon("KeepRight", "M12 21v-7l5-5M17 15V9h-6", "M12 14L7 9", otherBranch = true),
        Maneuver.Roundabout to icon("Roundabout", "M16 13a4 4 0 1 1-8 0a4 4 0 1 1 8 0M12 21v-4M12 9V3M9.5 5.5L12 3l2.5 2.5"),
        Maneuver.Arrive to icon("Arrive", "M6 21V4M6 5h11l-3 4 3 4H6"),
    )

    fun forManeuver(maneuver: Maneuver): ImageVector = checkNotNull(maneuverIcons[maneuver]) { "no icon for $maneuver" }

    fun forTravelMode(mode: TravelMode): ImageVector = when (mode) {
        TravelMode.Car -> Car
        TravelMode.Bike -> Bike
        TravelMode.Foot -> Foot
    }
}

private const val VIEWPORT = 24f
private const val STROKE_WIDTH = 2f
private const val FAINT_ALPHA = 0.35f

/** [secondaryPath] is drawn fainter when [otherBranch] is set: the road that is not taken at a fork. */
private fun icon(name: String, path: String, secondaryPath: String? = null, otherBranch: Boolean = false): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = VIEWPORT.dp,
        defaultHeight = VIEWPORT.dp,
        viewportWidth = VIEWPORT,
        viewportHeight = VIEWPORT,
    )
    builder.addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = STROKE_WIDTH,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
    if (secondaryPath != null) {
        builder.addPath(
            pathData = addPathNodes(secondaryPath),
            stroke = SolidColor(Color.Black),
            strokeAlpha = if (otherBranch) FAINT_ALPHA else 1f,
            strokeLineWidth = STROKE_WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}
