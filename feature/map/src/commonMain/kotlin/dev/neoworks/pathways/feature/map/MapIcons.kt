package dev.neoworks.pathways.feature.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The few Phosphor-style glyphs this screen needs, on Phosphor's 256-unit grid (MIT licensed). */
internal object MapIcons {
    val MagnifyingGlass: ImageVector by lazy {
        glyph("MagnifyingGlass") {
            circle(112f, 112f, 80f)
            moveTo(168.57f, 168.57f)
            lineTo(224f, 224f)
        }
    }

    /** A crosshair: "go to my location". */
    val Crosshair: ImageVector by lazy {
        glyph("Crosshair") {
            circle(128f, 128f, 72f)
            moveTo(128f, 24f)
            lineTo(128f, 56f)
            moveTo(128f, 200f)
            lineTo(128f, 232f)
            moveTo(24f, 128f)
            lineTo(56f, 128f)
            moveTo(200f, 128f)
            lineTo(232f, 128f)
        }
    }

    /** A crosshair with a dot: following the position. */
    val CrosshairDot: ImageVector by lazy {
        glyph("CrosshairDot") {
            circle(128f, 128f, 72f)
            circle(128f, 128f, 24f)
            moveTo(128f, 24f)
            lineTo(128f, 56f)
            moveTo(128f, 200f)
            lineTo(128f, 232f)
            moveTo(24f, 128f)
            lineTo(56f, 128f)
            moveTo(200f, 128f)
            lineTo(232f, 128f)
        }
    }

    /** An arrow pointing up: following the heading. */
    val NavigationArrow: ImageVector by lazy {
        glyph("NavigationArrow") {
            moveTo(128f, 32f)
            lineTo(208f, 224f)
            lineTo(128f, 184f)
            lineTo(48f, 224f)
            close()
        }
    }

    /** Stacked sheets: the region browser. */
    val Layers: ImageVector by lazy {
        glyph("Layers") {
            moveTo(128f, 32f)
            lineTo(232f, 88f)
            lineTo(128f, 144f)
            lineTo(24f, 88f)
            close()
            moveTo(24f, 128f)
            lineTo(128f, 184f)
            lineTo(232f, 128f)
            moveTo(24f, 168f)
            lineTo(128f, 224f)
            lineTo(232f, 168f)
        }
    }

    /** An arrow bending right: directions. */
    val Route: ImageVector by lazy {
        glyph("Route") {
            moveTo(48f, 208f)
            lineTo(48f, 120f)
            arcTo(24f, 24f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 72f, y1 = 96f)
            lineTo(200f, 96f)
            moveTo(152f, 48f)
            lineTo(200f, 96f)
            lineTo(152f, 144f)
        }
    }

    val X: ImageVector by lazy {
        glyph("X") {
            moveTo(200f, 56f)
            lineTo(56f, 200f)
            moveTo(200f, 200f)
            lineTo(56f, 56f)
        }
    }
}

/** A full circle as two arcs, which is how Phosphor draws them. */
private fun PathBuilder.circle(centerX: Float, centerY: Float, radius: Float) {
    moveTo(centerX - radius, centerY)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = centerX + radius, y1 = centerY)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = centerX - radius, y1 = centerY)
}

private fun glyph(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 256f,
    viewportHeight = 256f,
).path(
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 16f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = pathBuilder,
).build()
