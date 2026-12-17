package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The few icons this screen needs, in the style of the design system's own glyphs
 * (Phosphor, 256-unit grid, rounded strokes). Tinted by [dev.neoworks.ui.Icon].
 */
internal object RegionIcons {
    val ArrowLeft: ImageVector by lazy {
        strokeIcon("ArrowLeft") {
            moveTo(216f, 128f)
            lineTo(40f, 128f)
            moveTo(112f, 56f)
            lineTo(40f, 128f)
            lineTo(112f, 200f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(200f, 56f)
            lineTo(56f, 200f)
            moveTo(200f, 200f)
            lineTo(56f, 56f)
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            moveTo(128f, 40f)
            lineTo(128f, 152f)
            moveTo(80f, 104f)
            lineTo(128f, 152f)
            lineTo(176f, 104f)
            moveTo(40f, 160f)
            lineTo(40f, 208f)
            lineTo(216f, 208f)
            lineTo(216f, 160f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", strokeWidth = 24f) {
            moveTo(40f, 144f)
            lineTo(96f, 200f)
            lineTo(224f, 72f)
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            moveTo(216f, 56f)
            lineTo(40f, 56f)
            moveTo(200f, 56f)
            lineTo(200f, 208f)
            lineTo(56f, 208f)
            lineTo(56f, 56f)
            moveTo(88f, 56f)
            lineTo(88f, 40f)
            lineTo(168f, 40f)
            lineTo(168f, 56f)
            moveTo(104f, 104f)
            lineTo(104f, 160f)
            moveTo(152f, 104f)
            lineTo(152f, 160f)
        }
    }

    val MagnifyingGlass: ImageVector by lazy {
        strokeIcon("MagnifyingGlass") {
            moveTo(32f, 112f)
            arcTo(80f, 80f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 192f, y1 = 112f)
            arcTo(80f, 80f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 32f, y1 = 112f)
            moveTo(168.57f, 168.57f)
            lineTo(224f, 224f)
        }
    }

    val CaretRight: ImageVector by lazy {
        strokeIcon("CaretRight") {
            moveTo(96f, 48f)
            lineTo(176f, 128f)
            lineTo(96f, 208f)
        }
    }
}

private fun strokeIcon(name: String, strokeWidth: Float = 16f, pathBuilder: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 256f,
    viewportHeight = 256f,
).path(
    stroke = SolidColor(Color.Black),
    strokeLineWidth = strokeWidth,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = pathBuilder,
).build()
